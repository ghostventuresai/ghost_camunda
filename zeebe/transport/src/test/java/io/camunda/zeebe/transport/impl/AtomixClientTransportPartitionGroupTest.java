/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH under
 * one or more contributor license agreements. See the NOTICE file distributed
 * with this work for additional information regarding copyright ownership.
 * Licensed under the Camunda License 1.0. You may not use this file
 * except in compliance with the Camunda License 1.0.
 */
package io.camunda.zeebe.transport.impl;

import static org.assertj.core.api.Assertions.assertThat;

import io.atomix.cluster.AtomixCluster;
import io.atomix.utils.net.Address;
import io.camunda.zeebe.scheduler.testing.ActorSchedulerRule;
import io.camunda.zeebe.test.util.socket.SocketUtil;
import io.camunda.zeebe.transport.ClientRequest;
import io.camunda.zeebe.transport.ClientTransport;
import io.camunda.zeebe.transport.RequestHandler;
import io.camunda.zeebe.transport.RequestType;
import io.camunda.zeebe.transport.ServerOutput;
import io.camunda.zeebe.transport.ServerTransport;
import io.camunda.zeebe.transport.TransportFactory;
import io.camunda.zeebe.transport.impl.AtomixServerTransport.TopicSupplier;
import io.camunda.zeebe.util.buffer.DirectBufferWriter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.agrona.DirectBuffer;
import org.agrona.MutableDirectBuffer;
import org.agrona.concurrent.SnowflakeIdGenerator;
import org.junit.After;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

/**
 * Verifies that {@link AtomixClientTransportAdapter} routes requests to the correct topic based on
 * the partition group returned by {@link ClientRequest#getPartitionGroup()}.
 */
public class AtomixClientTransportPartitionGroupTest {

  @ClassRule public static final ActorSchedulerRule SCHEDULER_RULE = new ActorSchedulerRule();

  private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

  private AtomixCluster cluster;
  private TransportFactory transportFactory;
  private ClientTransport clientTransport;
  private ServerTransport serverTransport;

  @Before
  public void setUp() {
    final var socketAddress = SocketUtil.getNextAddress();
    final var address = Address.from(socketAddress.getHostName() + ":" + socketAddress.getPort());
    final var meterRegistry = new SimpleMeterRegistry();

    cluster =
        AtomixCluster.builder(meterRegistry)
            .withAddress(address)
            .withMemberId("0")
            .withClusterId("test-cluster")
            .build();
    cluster.start().join();

    transportFactory = new TransportFactory(SCHEDULER_RULE.get());
  }

  @After
  public void tearDown() throws Exception {
    if (clientTransport != null) {
      clientTransport.close();
    }
    if (serverTransport != null) {
      serverTransport.close();
    }
    cluster.stop().join();
  }

  @Test
  public void shouldRouteToCorrectTopicBasedOnPartitionGroup() {
    // given — server listens only on the "tenant1" prefixed topic
    final var requestIdGenerator = new SnowflakeIdGenerator(0);
    serverTransport =
        transportFactory.createServerTransport(
            cluster.getMessagingService(),
            requestIdGenerator,
            List.of(TopicSupplier.withPrefix("tenant1")));

    final var incomingRequest = new CompletableFuture<byte[]>();
    serverTransport.subscribe(0, RequestType.COMMAND, new CapturingHandler(incomingRequest)).join();

    // non-legacy client that derives topic from the request's partition group
    clientTransport = transportFactory.createClientTransport(cluster.getMessagingService());

    final var nodeAddress = cluster.getMessagingService().address().toString();

    // when — request targets the "tenant1" partition group
    final var response =
        clientTransport
            .sendRequestWithRetry(
                () -> nodeAddress, new PartitionGroupRequest("hello", "tenant1"), REQUEST_TIMEOUT)
            .join();

    // then — server received the request (it reached the "tenant1-command-api-0" topic)
    assertThat(response.byteArray()).isEqualTo("hello".getBytes());
    assertThat(incomingRequest.join()).isEqualTo("hello".getBytes());
  }

  @Test
  public void shouldUseDefaultGroupWhenNotOverridden() {
    // given — server listens on the "default" prefixed topic
    final var requestIdGenerator = new SnowflakeIdGenerator(0);
    serverTransport =
        transportFactory.createServerTransport(
            cluster.getMessagingService(),
            requestIdGenerator,
            List.of(TopicSupplier.withPrefix("default")));

    final var incomingRequest = new CompletableFuture<byte[]>();
    serverTransport.subscribe(0, RequestType.COMMAND, new CapturingHandler(incomingRequest)).join();

    clientTransport = transportFactory.createClientTransport(cluster.getMessagingService());

    final var nodeAddress = cluster.getMessagingService().address().toString();

    // when — request uses the default partition group (via interface default method)
    final var response =
        clientTransport
            .sendRequestWithRetry(
                () -> nodeAddress, new PartitionGroupRequest("world", "default"), REQUEST_TIMEOUT)
            .join();

    // then
    assertThat(response.byteArray()).isEqualTo("world".getBytes());
    assertThat(incomingRequest.join()).isEqualTo("world".getBytes());
  }

  private static final class PartitionGroupRequest implements ClientRequest {
    private final String msg;
    private final String partitionGroup;

    PartitionGroupRequest(final String msg, final String partitionGroup) {
      this.msg = msg;
      this.partitionGroup = partitionGroup;
    }

    @Override
    public int getPartitionId() {
      return 0;
    }

    @Override
    public RequestType getRequestType() {
      return RequestType.COMMAND;
    }

    @Override
    public String getPartitionGroup() {
      return partitionGroup;
    }

    @Override
    public int getLength() {
      return msg.length();
    }

    @Override
    public int write(final MutableDirectBuffer buffer, final int offset) {
      final var bytes = msg.getBytes();
      buffer.putBytes(offset, bytes);
      return bytes.length;
    }
  }

  private static final class CapturingHandler implements RequestHandler {
    private final CompletableFuture<byte[]> capture;

    CapturingHandler(final CompletableFuture<byte[]> capture) {
      this.capture = capture;
    }

    @Override
    public void onRequest(
        final ServerOutput serverOutput,
        final int partitionId,
        final long requestId,
        final DirectBuffer buffer,
        final int offset,
        final int length) {
      capture.complete(buffer.byteArray());
      serverOutput.sendResponse(
          new ServerResponseImpl()
              .writer(new DirectBufferWriter(buffer, offset, length))
              .setRequestId(requestId)
              .setPartitionId(partitionId));
    }
  }
}

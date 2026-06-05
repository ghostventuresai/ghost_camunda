/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH under
 * one or more contributor license agreements. See the NOTICE file distributed
 * with this work for additional information regarding copyright ownership.
 * Licensed under the Camunda License 1.0. You may not use this file
 * except in compliance with the Camunda License 1.0.
 */
package io.camunda.zeebe.engine.state.appliers;

import io.camunda.zeebe.engine.state.TypedEventApplier;
import io.camunda.zeebe.protocol.impl.record.value.message.MessageStartCorrelationKeyLockReleaseRecord;
import io.camunda.zeebe.protocol.record.intent.MessageStartCorrelationKeyLockReleaseIntent;

/**
 * Applier for {@link MessageStartCorrelationKeyLockReleaseIntent#QUERIED}.
 *
 * <p>Emitted on {@code P_B} as an acknowledgement that a holder-liveness query was processed. There
 * is no state to mutate: the query reads element-instance state but persists nothing, and the
 * release decision is carried by the reply command back to {@code P_K}. The event exists purely for
 * an observable stream trail of the pull lookup.
 */
final class MessageStartCorrelationKeyLockReleaseQueriedV1Applier
    implements TypedEventApplier<
        MessageStartCorrelationKeyLockReleaseIntent, MessageStartCorrelationKeyLockReleaseRecord> {

  @Override
  public void applyState(final long key, final MessageStartCorrelationKeyLockReleaseRecord value) {
    // no-op: see class Javadoc
  }
}

/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH under
 * one or more contributor license agreements. See the NOTICE file distributed
 * with this work for additional information regarding copyright ownership.
 * Licensed under the Camunda License 1.0. You may not use this file
 * except in compliance with the Camunda License 1.0.
 */
package io.camunda.it.rdbms.db.variables;

import static io.camunda.it.rdbms.db.fixtures.CommonFixtures.nextKey;
import static io.camunda.it.rdbms.db.fixtures.CommonFixtures.nextStringId;
import static org.assertj.core.api.Assertions.assertThat;

import io.camunda.db.rdbms.RdbmsService;
import io.camunda.db.rdbms.read.service.ProcessDefinitionVariableNameLookupDbReader;
import io.camunda.db.rdbms.write.RdbmsWriters;
import io.camunda.it.rdbms.db.fixtures.ProcessDefinitionFixtures;
import io.camunda.it.rdbms.db.fixtures.ProcessInstanceFixtures;
import io.camunda.it.rdbms.db.fixtures.VariableFixtures;
import io.camunda.it.rdbms.db.util.CamundaRdbmsInvocationContextProviderExtension;
import io.camunda.it.rdbms.db.util.CamundaRdbmsTestApplication;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

@Tag("rdbms")
@ExtendWith(CamundaRdbmsInvocationContextProviderExtension.class)
public class ProcessDefinitionVariableNameLookupIT {

  @TestTemplate
  public void shouldIncrementRefCountForEachVariableCreated(
      final CamundaRdbmsTestApplication testApplication) {
    // given
    final RdbmsService rdbmsService = testApplication.getRdbmsService();
    final long procDefKey = nextKey();
    final String varName = "amount-" + nextStringId();
    final String tenantId = "tenant-" + nextStringId();

    // when: two process instances each contribute one variable with the same name
    createInstanceWithVariable(rdbmsService, procDefKey, varName, tenantId);
    createInstanceWithVariable(rdbmsService, procDefKey, varName, tenantId);

    // then
    assertThat(lookupReader(testApplication).findRefCount(procDefKey, tenantId, varName))
        .isEqualTo(2);
  }

  @TestTemplate
  public void shouldDecrementRefCountWhenProcessInstanceVariablesDeleted(
      final CamundaRdbmsTestApplication testApplication) {
    // given
    final RdbmsService rdbmsService = testApplication.getRdbmsService();
    final long procDefKey = nextKey();
    final String varName = "price-" + nextStringId();
    final String tenantId = "tenant-" + nextStringId();

    final long piKey1 = createInstanceWithVariable(rdbmsService, procDefKey, varName, tenantId);
    createInstanceWithVariable(rdbmsService, procDefKey, varName, tenantId);

    // when: delete one process instance's variables
    final RdbmsWriters writers = rdbmsService.createWriter(0L);
    writers.getVariableWriter().deleteProcessInstanceRelatedData(List.of(piKey1), 100);
    writers.flush();

    // then: ref count drops from 2 to 1
    assertThat(lookupReader(testApplication).findRefCount(procDefKey, tenantId, varName))
        .isEqualTo(1);
  }

  @TestTemplate
  public void shouldRemoveLookupEntryWhenRefCountReachesZero(
      final CamundaRdbmsTestApplication testApplication) {
    // given
    final RdbmsService rdbmsService = testApplication.getRdbmsService();
    final long procDefKey = nextKey();
    final String varName = "status-" + nextStringId();
    final String tenantId = "tenant-" + nextStringId();

    final long piKey = createInstanceWithVariable(rdbmsService, procDefKey, varName, tenantId);

    // when: delete the only process instance's variables
    final RdbmsWriters writers = rdbmsService.createWriter(0L);
    writers.getVariableWriter().deleteProcessInstanceRelatedData(List.of(piKey), 100);
    writers.flush();

    // then: the entry is cleaned up entirely (zero-ref cleanup ran)
    assertThat(lookupReader(testApplication).findRefCount(procDefKey, tenantId, varName)).isNull();
  }

  @TestTemplate
  public void shouldDeleteAllLookupEntriesWhenProcessDefinitionDeleted(
      final CamundaRdbmsTestApplication testApplication) {
    // given
    final RdbmsService rdbmsService = testApplication.getRdbmsService();
    final RdbmsWriters writers = rdbmsService.createWriter(0L);

    final var processDef =
        ProcessDefinitionFixtures.createAndSaveRandomProcessDefinition(writers, b -> b);
    final long procDefKey = processDef.processDefinitionKey();
    final String tenantId = "tenant-" + nextStringId();
    final String varNameA = "var-a-" + nextStringId();
    final String varNameB = "var-b-" + nextStringId();

    createInstanceWithVariable(rdbmsService, procDefKey, varNameA, tenantId);
    createInstanceWithVariable(rdbmsService, procDefKey, varNameB, tenantId);

    // when
    writers.getProcessDefinitionWriter().deleteByKeys(List.of(procDefKey));

    // then: both lookup entries are gone
    final var mapper = lookupReader(testApplication);
    assertThat(mapper.findRefCount(procDefKey, tenantId, varNameA)).isNull();
    assertThat(mapper.findRefCount(procDefKey, tenantId, varNameB)).isNull();
  }

  // ---------------------------------------------------------------------------

  /**
   * Creates a persisted process instance and one variable linked to it (populating the lookup
   * table), and returns the process instance key.
   */
  private long createInstanceWithVariable(
      final RdbmsService rdbmsService,
      final long processDefinitionKey,
      final String varName,
      final String tenantId) {

    final RdbmsWriters writers = rdbmsService.createWriter(0L);

    final var processInstance =
        ProcessInstanceFixtures.createRandomized(
            b -> b.processDefinitionKey(processDefinitionKey).tenantId(tenantId));
    ProcessInstanceFixtures.createAndSaveProcessInstance(writers, processInstance);

    final var variable =
        VariableFixtures.createRandomized(
            b ->
                b.processInstanceKey(processInstance.processInstanceKey())
                    .name(varName)
                    .tenantId(tenantId));
    VariableFixtures.createAndSaveVariableWithLookup(rdbmsService, variable, processDefinitionKey);

    return processInstance.processInstanceKey();
  }

  private ProcessDefinitionVariableNameLookupDbReader lookupReader(
      final CamundaRdbmsTestApplication testApplication) {
    return testApplication.bean(ProcessDefinitionVariableNameLookupDbReader.class);
  }
}

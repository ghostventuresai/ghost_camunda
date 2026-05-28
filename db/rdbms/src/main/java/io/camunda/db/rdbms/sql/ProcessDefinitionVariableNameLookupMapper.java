/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH under
 * one or more contributor license agreements. See the NOTICE file distributed
 * with this work for additional information regarding copyright ownership.
 * Licensed under the Camunda License 1.0. You may not use this file
 * except in compliance with the Camunda License 1.0.
 */
package io.camunda.db.rdbms.sql;

import io.camunda.db.rdbms.write.domain.ProcessDefinitionVariableNameLookupDbModel;
import java.util.List;

public interface ProcessDefinitionVariableNameLookupMapper {

  /**
   * Inserts a new lookup entry with REF_COUNT=1, or increments REF_COUNT by 1 if the entry already
   * exists for the given (processDefinitionId, tenantId, varName) combination.
   */
  void upsertLookupEntry(ProcessDefinitionVariableNameLookupDbModel model);

  /**
   * Recalculates the REF_COUNT for all lookup entries belonging to the given process definition
   * IDs, based on the actual count of variables in the VARIABLE table.
   */
  void recalculateRefCounts(List<String> processDefinitionIds);

  /** Deletes all lookup entries with REF_COUNT = 0 for the given process definition IDs. */
  void deleteZeroRefCountEntries(List<String> processDefinitionIds);
}

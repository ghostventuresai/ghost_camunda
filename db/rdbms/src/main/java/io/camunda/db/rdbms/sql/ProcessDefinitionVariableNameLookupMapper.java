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
import org.apache.ibatis.annotations.Param;

public interface ProcessDefinitionVariableNameLookupMapper {

  /**
   * Inserts a new lookup entry with REF_COUNT=1, or increments REF_COUNT by 1 if the entry already
   * exists for the given (processDefinitionKey, tenantId, varName) combination.
   */
  void upsertLookupEntry(ProcessDefinitionVariableNameLookupDbModel model);

  /**
   * For each distinct (processDefinitionKey, tenantId, varName) combination found in the VARIABLE
   * table for the given process instance keys, decrements REF_COUNT by the number of matching
   * variable rows. The join through PROCESS_INSTANCE resolves the processDefinitionKey. Only
   * applied while REF_COUNT is sufficient to avoid negative counts.
   */
  void decrementRefCount(List<Long> processInstanceKeys);

  /**
   * Deletes lookup entries with REF_COUNT = 0 whose PROCESS_DEFINITION_KEY belongs to any of the
   * given process instances.
   */
  void deleteZeroRefCountEntry(List<Long> processInstanceKeys);

  /** Deletes all lookup entries for the given process definition keys, regardless of REF_COUNT. */
  void deleteByProcessDefinitionKeys(List<Long> processDefinitionKeys);

  /**
   * Returns the REF_COUNT for a single lookup entry, or {@code null} if the entry does not exist.
   */
  Integer findRefCount(
      @Param("processDefinitionKey") long processDefinitionKey,
      @Param("tenantId") String tenantId,
      @Param("varName") String varName);
}

/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH under
 * one or more contributor license agreements. See the NOTICE file distributed
 * with this work for additional information regarding copyright ownership.
 * Licensed under the Camunda License 1.0. You may not use this file
 * except in compliance with the Camunda License 1.0.
 */
package io.camunda.db.rdbms.sql;

import io.camunda.db.rdbms.write.domain.ProcessDefinitionVariableNameLookupDbModel;

public interface ProcessDefinitionVariableNameLookupMapper {

  /**
   * Inserts a new lookup entry with REF_COUNT=1, or increments REF_COUNT by 1 if the entry already
   * exists for the given (processDefinitionKey, tenantId, varName) combination.
   */
  void upsertLookupEntry(ProcessDefinitionVariableNameLookupDbModel model);

  /**
   * Decrements REF_COUNT by 1 for the given (processDefinitionKey, tenantId, varName) tuple. The
   * decrement is only applied while REF_COUNT is greater than 0 to avoid negative counts.
   */
  void decrementRefCount(ProcessDefinitionVariableNameLookupDbModel model);

  /**
   * Deletes a single lookup entry if its REF_COUNT is 0 for the given (processDefinitionKey,
   * tenantId, varName) tuple.
   */
  void deleteZeroRefCountEntry(ProcessDefinitionVariableNameLookupDbModel model);
}

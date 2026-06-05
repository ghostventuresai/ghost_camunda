/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH under
 * one or more contributor license agreements. See the NOTICE file distributed
 * with this work for additional information regarding copyright ownership.
 * Licensed under the Camunda License 1.0. You may not use this file
 * except in compliance with the Camunda License 1.0.
 */
package io.camunda.db.rdbms.read.service;

import io.camunda.db.rdbms.sql.ProcessDefinitionVariableNameLookupMapper;

public class ProcessDefinitionVariableNameLookupDbReader {

  private final ProcessDefinitionVariableNameLookupMapper mapper;

  public ProcessDefinitionVariableNameLookupDbReader(
      final ProcessDefinitionVariableNameLookupMapper mapper) {
    this.mapper = mapper;
  }

  /**
   * Returns the REF_COUNT for a single lookup entry, or {@code null} if the entry does not exist.
   */
  public Integer findRefCount(
      final long processDefinitionKey, final String tenantId, final String varName) {
    return mapper.findRefCount(processDefinitionKey, tenantId, varName);
  }
}

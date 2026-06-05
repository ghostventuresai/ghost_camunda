/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH under
 * one or more contributor license agreements. See the NOTICE file distributed
 * with this work for additional information regarding copyright ownership.
 * Licensed under the Camunda License 1.0. You may not use this file
 * except in compliance with the Camunda License 1.0.
 */
package io.camunda.authentication.config.spi;

import io.camunda.search.entities.UserEntity;
import io.camunda.security.api.model.CamundaAuthentication;
import io.camunda.security.core.port.out.UserDetailsPort;
import io.camunda.service.registry.ServiceRegistry;

/**
 * Host-supplied {@link UserDetailsPort} resolving basic-auth users from OC's user services. The
 * lookup logic was previously housed in the hand-rolled {@code CamundaUserDetailsService}; the
 * camunda-security-library now owns the Spring Security {@code UserDetailsService} plumbing and
 * only needs the host to supply this scope-agnostic port (camunda/camunda-security-library#372).
 *
 * <p>CSL maps a {@code null} return to {@code UsernameNotFoundException}, so every not-found or
 * lookup failure resolves to {@code null} here.
 */
public final class UserDetailsAdapter implements UserDetailsPort {

  private final ServiceRegistry serviceRegistry;

  public UserDetailsAdapter(final ServiceRegistry serviceRegistry) {
    this.serviceRegistry = serviceRegistry;
  }

  @Override
  public CamundaUserDetails loadUser(final String username) {
    if (username == null || username.isBlank()) {
      return null;
    }
    final UserEntity user = getUser(username);
    if (user == null) {
      return null;
    }
    return new CamundaUserDetails(user.username(), user.password());
  }

  private UserEntity getUser(final String username) {
    try {
      // TODO physical-tenant resolution is a later slice (camunda/camunda#54729, #54730); this
      // adapter is its home. Until then basic-auth users are resolved from the "default" tenant.
      return serviceRegistry
          .userServices("default")
          .getUser(username, CamundaAuthentication.anonymous());
    } catch (final Exception e) {
      // Not found or transient lookup failure — CSL maps null to UsernameNotFoundException.
      return null;
    }
  }
}

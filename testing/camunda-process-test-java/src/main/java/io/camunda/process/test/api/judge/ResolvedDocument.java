/*
 * Copyright © 2017 camunda services GmbH (info@camunda.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.camunda.process.test.api.judge;

import io.camunda.client.api.response.DocumentReferenceResponse;

/**
 * A Camunda document reference paired with the outcome of resolving its binary content, passed to
 * {@link MultimodalChatModelAdapter#generate(String, java.util.List)} so a custom {@link
 * ChatModelAdapter} preset can attach the content as structured blocks for its target LLM API.
 *
 * <p>The {@link #reference()} is the first-class Camunda primitive — read document id, store id,
 * content hash, and metadata (file name, mime type, …) from it directly.
 *
 * <p>If {@link #content()} is {@code null} and {@link #errorMessage()} is set, the reference could
 * not be resolved. Consumers should still surface the metadata so the judge can reason about the
 * gap.
 */
public final class ResolvedDocument {

  private final DocumentReferenceResponse reference;
  private final byte[] content;
  private final String errorMessage;

  private ResolvedDocument(
      final DocumentReferenceResponse reference, final byte[] content, final String errorMessage) {
    this.reference = reference;
    this.content = content;
    this.errorMessage = errorMessage;
  }

  public static ResolvedDocument resolved(
      final DocumentReferenceResponse reference, final byte[] content) {
    return new ResolvedDocument(reference, content, null);
  }

  public static ResolvedDocument failed(
      final DocumentReferenceResponse reference, final String errorMessage) {
    return new ResolvedDocument(reference, null, errorMessage);
  }

  /**
   * @return the original Camunda document reference, never {@code null}
   */
  public DocumentReferenceResponse reference() {
    return reference;
  }

  /**
   * @return the downloaded binary content, or {@code null} if resolution failed
   */
  public byte[] content() {
    return content;
  }

  /**
   * @return the failure reason, or {@code null} when resolution succeeded
   */
  public String errorMessage() {
    return errorMessage;
  }

  public boolean isResolved() {
    return errorMessage == null && content != null;
  }
}

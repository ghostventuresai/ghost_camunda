// Package esutil provides shared Elasticsearch query helpers used by the
// per-product metric packages (optimize, operate, ...).
package esutil

import (
	"bytes"
	"context"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"strings"
	"time"
)

// The client information to connect to Elasticsearch
type Client struct {
	httpClient *http.Client
	baseURL    string
}

type countResponse struct {
	Count int64 `json:"count"`
}

func NewClient(baseURL string) *Client {
	return &Client{
		httpClient: &http.Client{Timeout: 30 * time.Second},
		baseURL:    strings.TrimRight(baseURL, "/"),
	}
}

// Count runs a _count request against the given index pattern. `query` must be
// the inner query clause (e.g. `{"match_all":{}}`); it is wrapped in
// `{"query": ...}` before being sent.
func (c *Client) Count(ctx context.Context, index, query string) (int64, error) {
	body := fmt.Appendf(nil, `{"query": %s}`, query)

	endpoint := fmt.Sprintf("%s/%s/_count", c.baseURL, url.PathEscape(index))

	req, err := http.NewRequestWithContext(ctx, http.MethodPost, endpoint, bytes.NewReader(body))
	if err != nil {
		return 0, fmt.Errorf("build count request: %w", err)
	}
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Accept", "application/json")

	res, err := c.httpClient.Do(req)
	if err != nil {
		return 0, fmt.Errorf("elasticsearch count %s: %w", index, err)
	}
	defer res.Body.Close() //nolint:errcheck

	if res.StatusCode < 200 || res.StatusCode >= 300 {
		snippet, _ := io.ReadAll(io.LimitReader(res.Body, 512))
		return 0, fmt.Errorf("elasticsearch %s: %s: %s", index, res.Status, strings.TrimSpace(string(snippet)))
	}

	var parsed countResponse
	if err := json.NewDecoder(res.Body).Decode(&parsed); err != nil {
		return 0, fmt.Errorf("decode count response: %w", err)
	}
	return parsed.Count, nil
}

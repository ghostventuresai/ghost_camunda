package esutil

import (
	"context"
	"encoding/json"
	"io"
	"net/http"
	"strings"
	"testing"
)

type roundTripFunc func(*http.Request) (*http.Response, error)

func (f roundTripFunc) RoundTrip(r *http.Request) (*http.Response, error) { return f(r) }

func newMockClient(rt roundTripFunc) *Client {
	c := NewClient("http://es.test")
	c.httpClient.Transport = rt
	return c
}

func TestCount_RequestShape(t *testing.T) {
	var gotReq *http.Request
	var gotBody []byte
	c := newMockClient(func(r *http.Request) (*http.Response, error) {
		gotReq = r
		gotBody, _ = io.ReadAll(r.Body)
		return &http.Response{
			StatusCode: 200,
			Body:       io.NopCloser(strings.NewReader(`{"count":42}`)),
		}, nil
	})

	count, err := c.Count(context.Background(), "operate-list-view-*", `{"match_all":{}}`)
	if err != nil {
		t.Fatalf("Count returned error: %v", err)
	}
	if count != 42 {
		t.Errorf("count = %d, want 42", count)
	}
	if gotReq.Method != http.MethodPost {
		t.Errorf("method = %q, want POST", gotReq.Method)
	}
	if got := gotReq.Header.Get("Content-Type"); got != "application/json" {
		t.Errorf("Content-Type = %q, want application/json", got)
	}
	if !json.Valid(gotBody) {
		t.Errorf("body is not valid JSON: %s", gotBody)
	}
}

func TestCount_WrapsQueryClause(t *testing.T) {
	var gotBody []byte
	c := newMockClient(func(r *http.Request) (*http.Response, error) {
		gotBody, _ = io.ReadAll(r.Body)
		return &http.Response{
			StatusCode: 200,
			Body:       io.NopCloser(strings.NewReader(`{"count":0}`)),
		}, nil
	})

	const inner = `{"term":{"joinRelation":"processInstance"}}`
	if _, err := c.Count(context.Background(), "idx", inner); err != nil {
		t.Fatalf("Count returned error: %v", err)
	}

	var parsed map[string]json.RawMessage
	if err := json.Unmarshal(gotBody, &parsed); err != nil {
		t.Fatalf("unmarshal body: %v", err)
	}
	if _, ok := parsed["query"]; !ok {
		t.Errorf("body missing top-level \"query\" key: %s", gotBody)
	}
}

func TestCount_HTTPError(t *testing.T) {
	c := newMockClient(func(*http.Request) (*http.Response, error) {
		return &http.Response{
			StatusCode: 500,
			Status:     "500 Internal Server Error",
			Body:       io.NopCloser(strings.NewReader(`{"error":"boom"}`)),
		}, nil
	})
	if _, err := c.Count(context.Background(), "idx", `{"match_all":{}}`); err == nil {
		t.Fatal("expected error on 500 response, got nil")
	}
}

func TestCount_PropagatesContextCancel(t *testing.T) {
	c := newMockClient(func(r *http.Request) (*http.Response, error) {
		<-r.Context().Done()
		return nil, r.Context().Err()
	})

	ctx, cancel := context.WithCancel(context.Background())
	cancel()

	if _, err := c.Count(ctx, "idx", `{"match_all":{}}`); err == nil {
		t.Fatal("expected error from cancelled context, got nil")
	}
}

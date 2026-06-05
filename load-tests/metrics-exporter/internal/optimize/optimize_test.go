package optimize

import (
	"context"
	"encoding/json"
	"io"
	"net/http"
	"net/http/httptest"
	"testing"

	"github.com/prometheus/client_golang/prometheus"
	"github.com/prometheus/client_golang/prometheus/testutil"
	"go.uber.org/zap"

	"github.com/camunda/camunda/load-tests/metrics-exporter/internal/esutil"
)

func newCountServer(t *testing.T, body string, status int) *httptest.Server {
	t.Helper()
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		reqBody, _ := io.ReadAll(r.Body)
		if !json.Valid(reqBody) {
			t.Errorf("request body is not valid JSON: %s", reqBody)
		}
		w.WriteHeader(status)
		_, _ = w.Write([]byte(body))
	}))
	t.Cleanup(srv.Close)
	return srv
}

func TestCollector_SetsGauges(t *testing.T) {
	srv := newCountServer(t, `{"count":3}`, http.StatusOK)
	c := New(esutil.NewClient(srv.URL), zap.NewNop(), prometheus.NewRegistry())
	if err := c.Collect(context.Background()); err != nil {
		t.Fatalf("Collect returned error: %v", err)
	}
	if got := testutil.ToFloat64(c.processInstancesTotal); got != 3 {
		t.Errorf("processInstancesTotal = %v, want 3", got)
	}
	if got := testutil.ToFloat64(c.processInstancesCompleted); got != 3 {
		t.Errorf("processInstancesCompleted = %v, want 3", got)
	}
}

package operate

import (
	"context"
	"fmt"

	"github.com/prometheus/client_golang/prometheus"
	"go.uber.org/zap"

	"github.com/camunda/camunda/load-tests/metrics-exporter/internal/esutil"
)

const (
	namespace = "camunda_exporter"
	subsystem = "operate"
)

// Collector gathers metrics for Camunda Operate from Elasticsearch.
type Collector struct {
	esClient *esutil.Client
	logger   *zap.Logger

	rootProcessInstancesTotal     prometheus.Gauge
	rootProcessInstancesCompleted prometheus.Gauge
}

func New(esClient *esutil.Client, logger *zap.Logger, reg prometheus.Registerer) *Collector {
	c := &Collector{
		esClient: esClient,
		logger:   logger,
		rootProcessInstancesTotal: prometheus.NewGauge(prometheus.GaugeOpts{
			Namespace: namespace,
			Subsystem: subsystem,
			Name:      "root_process_instances",
			Help:      "Number of Operate root process instance documents.",
		}),
		rootProcessInstancesCompleted: prometheus.NewGauge(prometheus.GaugeOpts{
			Namespace: namespace,
			Subsystem: subsystem,
			Name:      "root_process_instances_completed",
			Help:      "Number of completed Operate root process instance documents.",
		}),
	}
	reg.MustRegister(c.rootProcessInstancesTotal)
	reg.MustRegister(c.rootProcessInstancesCompleted)
	return c
}

func (c *Collector) Name() string { return "operate" }

func (c *Collector) Collect(ctx context.Context) error {
	if err := c.collectCompletedRootProcessInstances(ctx); err != nil {
		return err
	}

	if err := c.collectTotalRootProcessInstances(ctx); err != nil {
		return err
	}

	return nil
}

func (c *Collector) collectTotalRootProcessInstances(ctx context.Context) error {
	const query = `{"term":{"joinRelation":"processInstance"}}`

	c.logger.Debug("Collecting total Operate root process instances")
	count, err := c.esClient.Count(ctx, "operate-list-view-*", query)
	if err != nil {
		return fmt.Errorf("error while collecting Operate total process instances: %w", err)
	}
	c.rootProcessInstancesTotal.Set(float64(count))
	return nil
}

func (c *Collector) collectCompletedRootProcessInstances(ctx context.Context) error {
	const query = `{
		"bool": {
			"must": [
				{"term": {"joinRelation": "processInstance"}},
				{"exists":{"field":"endDate"}}
			]
		}
	}`

	c.logger.Debug("Collecting completed Operate root process instances")
	count, err := c.esClient.Count(ctx, "operate-list-view-*", query)
	if err != nil {
		return fmt.Errorf("error while collecting Operate completed process instances: %w", err)
	}
	c.rootProcessInstancesCompleted.Set(float64(count))
	return nil
}

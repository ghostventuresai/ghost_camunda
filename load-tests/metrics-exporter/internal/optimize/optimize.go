package optimize

import (
	"context"
	"fmt"

	"github.com/prometheus/client_golang/prometheus"
	"go.uber.org/zap"

	"github.com/camunda/camunda/load-tests/metrics-exporter/internal/esutil"
)

const (
	namespace = "camunda_exporter"
	subsystem = "optimize"
)

// Collector gathers metrics for Camunda Optimize from Elasticsearch.
type Collector struct {
	esClient *esutil.Client
	logger   *zap.Logger

	processInstancesCompleted prometheus.Gauge
	processInstancesTotal     prometheus.Gauge
}

func New(esClient *esutil.Client, logger *zap.Logger, reg prometheus.Registerer) *Collector {
	c := &Collector{
		esClient: esClient,
		logger:   logger,
		processInstancesCompleted: prometheus.NewGauge(prometheus.GaugeOpts{
			Namespace: namespace,
			Subsystem: subsystem,
			Name:      "process_instances_completed",
			Help:      "Number of completed Optimize process instance documents (endDate field present).",
		}),
		processInstancesTotal: prometheus.NewGauge(prometheus.GaugeOpts{
			Namespace: namespace,
			Subsystem: subsystem,
			Name:      "process_instances",
			Help:      "Number of all Optimize process instance documents.",
		}),
	}
	reg.MustRegister(c.processInstancesCompleted)
	reg.MustRegister(c.processInstancesTotal)
	return c
}

func (c *Collector) Name() string { return "optimize" }

func (c *Collector) Collect(ctx context.Context) error {
	if err := c.collectCompletedProcessInstances(ctx); err != nil {
		return err
	}

	if err := c.collectTotalProcessInstances(ctx); err != nil {
		return err
	}

	return nil
}

func (c *Collector) collectCompletedProcessInstances(ctx context.Context) error {
	const query = `{"exists":{"field":"endDate"}}`

	c.logger.Debug("Collecting Optimize completed process instances")
	count, err := c.esClient.Count(ctx, "optimize-process-instance-*", query)
	if err != nil {
		return fmt.Errorf("error while collecting Optimize completed process instances: %w", err)
	}
	c.processInstancesCompleted.Set(float64(count))
	return nil
}

func (c *Collector) collectTotalProcessInstances(ctx context.Context) error {
	const query = `{"match_all":{}}`

	c.logger.Debug("Collecting Optimize total process instances")
	count, err := c.esClient.Count(ctx, "optimize-process-instance-*", query)
	if err != nil {
		return fmt.Errorf("error while collecting Optimize total process instances: %w", err)
	}
	c.processInstancesTotal.Set(float64(count))
	return nil
}

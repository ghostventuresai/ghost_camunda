/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH under
 * one or more contributor license agreements. See the NOTICE file distributed
 * with this work for additional information regarding copyright ownership.
 * Licensed under the Camunda License 1.0. You may not use this file
 * except in compliance with the Camunda License 1.0.
 */

import {useState, useEffect} from 'react';

import {useErrorHandling} from 'hooks';
import {showError} from 'notifications';
import {DashboardRenderer, Loading} from 'components';
import {evaluateReport} from 'services';
import {t} from 'translation';

import {DATE_PRESETS, FilterBar} from './FilterBar';
import {loadAgenticDashboard} from './service';

import './AgenticControlPlane.scss';

interface DateFilter {
  type: string;
  filterLevel: string;
  data: {
    type: string;
    start: {value: number; unit: string};
    end: null;
    excludeUndefined: boolean;
    includeUndefined: boolean;
  };
}

function presetToFilter(preset: (typeof DATE_PRESETS)[number]): DateFilter {
  return {
    type: 'instanceEndDate',
    filterLevel: 'instance',
    data: {
      type: 'rolling',
      start: {value: preset.value, unit: preset.unit},
      end: null,
      excludeUndefined: false,
      includeUndefined: false,
    },
  };
}

export function AgenticControlPlane() {
  const [preset, setPreset] = useState('30d');
  const [dashboard, setDashboard] = useState<{tiles: unknown[]; availableFilters: unknown[]} | null>(null);
  const {mightFail} = useErrorHandling();

  useEffect(() => {
    mightFail(loadAgenticDashboard(), setDashboard, showError);
  }, [mightFail]);

  const selectedPreset = DATE_PRESETS.find((p) => p.id === preset)!;
  const filter = [presetToFilter(selectedPreset)];

  if (!dashboard) {
    return <Loading />;
  }

  return (
    <div className="AgenticControlPlane">
      <div className="header">
        <h1 className="title">{t('agenticControlPlane.title')}</h1>
        <p className="description">{t('agenticControlPlane.description')}</p>
      </div>
      <FilterBar preset={preset} onPresetChange={setPreset} />
      <DashboardRenderer loadTile={evaluateReport} tiles={dashboard.tiles} filter={filter} />
    </div>
  );
}

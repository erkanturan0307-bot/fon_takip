(() => {
  'use strict';

  const STORAGE_KEY = 'fongetiri_state_v1';

  const DEFAULT_FUNDS = [
    {
      id: 'VK6',
      code: 'VK6',
      name: 'V Portföy VakıfBank Para Piyasası (TL) Fonu',
      bank: 'VakıfBank (V Portföy)',
      badgeClass: 'badge-vakif',
      tefas: 'Kapalı',
      monthly1m: 2.77,
      annual1y: 45.04,
      fee: 1.30,
      custom: false
    },
    {
      id: 'PPI',
      code: 'PPI',
      name: 'Yapı Kredi Portföy Üçüncü Para Piyasası (TL) Fonu',
      bank: 'Yapı Kredi Portföy',
      badgeClass: 'badge-yk',
      tefas: 'Açık',
      monthly1m: 2.79,
      annual1y: 44.50,
      fee: 0.70,
      custom: false
    },
    {
      id: 'YPT',
      code: 'YPT',
      name: 'Yapı Kredi Portföy Para Piyasası Serbest (TL) Fonu',
      bank: 'Yapı Kredi Portföy',
      badgeClass: 'badge-yk',
      tefas: 'Kapalı',
      monthly1m: 2.96,
      annual1y: 45.34,
      fee: 1.00,
      custom: false
    },
    {
      id: 'TZL',
      code: 'TZL',
      name: 'Ziraat Portföy Para Piyasası (TL) Fonu',
      bank: 'Ziraat Portföy',
      badgeClass: 'badge-ziraat',
      tefas: 'Açık',
      monthly1m: 2.88,
      annual1y: 44.88,
      fee: 1.20,
      custom: false
    },
    {
      id: 'ZPO',
      code: 'ZPO',
      name: 'Ziraat Portföy Para Piyasası Katılım (TL) Fonu',
      bank: 'Ziraat Portföy (Faizsiz)',
      badgeClass: 'badge-ziraat',
      tefas: 'Açık',
      monthly1m: 2.72,
      annual1y: 42.10,
      fee: 1.15,
      custom: false
    }
  ];

  const DEFAULT_STATE = {
    mode: 'single', // 'single' | 'portfolio'
    selectedFundId: 'VK6',
    weights: {
      VK6: 40,
      PPI: 30,
      YPT: 0,
      TZL: 30,
      ZPO: 0
    },
    initialAmount: 100000,
    monthlyAdd: 10000,
    horizonMonths: 36,
    annualStepUp: 0,
    rateBasis: 'monthly1m', // 'monthly1m' | 'annual1y' | 'custom'
    customMonthlyRate: 2.85,
    taxOption: '17.5', // '17.5' | '10' | '15' | '0' | 'custom'
    customTaxRate: 17.5,
    annualRateChange: 0,
    showAllRows: false,
    funds: DEFAULT_FUNDS.map(f => ({ ...f }))
  };

  let state = loadState();
  let lastSchedule = [];

  // DOM Elements
  const el = {
    fundList: document.getElementById('fundList'),
    tabSingle: document.getElementById('tabSingle'),
    tabPortfolio: document.getElementById('tabPortfolio'),
    modeHint: document.getElementById('modeHint'),
    portfolioWeightSummary: document.getElementById('portfolioWeightSummary'),
    totalWeightBadge: document.getElementById('totalWeightBadge'),

    initialAmount: document.getElementById('initialAmount'),
    monthlyAdd: document.getElementById('monthlyAdd'),
    horizonMonths: document.getElementById('horizonMonths'),
    annualStepUp: document.getElementById('annualStepUp'),

    rateBasis: document.getElementById('rateBasis'),
    customRateBox: document.getElementById('customRateBox'),
    customMonthlyRate: document.getElementById('customMonthlyRate'),
    customRateVal: document.getElementById('customRateVal'),
    customRateAnnualEq: document.getElementById('customRateAnnualEq'),

    taxRate: document.getElementById('taxRate'),
    customTaxBox: document.getElementById('customTaxBox'),
    customTaxInput: document.getElementById('customTaxInput'),
    annualRateChange: document.getElementById('annualRateChange'),

    activeFundBanner: document.getElementById('activeFundBanner'),
    kpiEndLabel: document.getElementById('kpiEndLabel'),
    kpiNetFinal: document.getElementById('kpiNetFinal'),
    kpiGrossFinal: document.getElementById('kpiGrossFinal'),
    kpiTotalPrincipal: document.getElementById('kpiTotalPrincipal'),
    kpiPrincipalBreakdown: document.getElementById('kpiPrincipalBreakdown'),
    kpiNetProfit: document.getElementById('kpiNetProfit'),
    kpiTaxPaid: document.getElementById('kpiTaxPaid'),
    kpiPassiveLabel: document.getElementById('kpiPassiveLabel'),
    kpiLastMonthGain: document.getElementById('kpiLastMonthGain'),
    kpiMultiplier: document.getElementById('kpiMultiplier'),

    chartSubtitle: document.getElementById('chartSubtitle'),
    growthChart: document.getElementById('growthChart'),
    chartTooltip: document.getElementById('chartTooltip'),
    compHorizonLabel: document.getElementById('compHorizonLabel'),
    comparisonBars: document.getElementById('comparisonBars'),

    scheduleBody: document.getElementById('scheduleBody'),
    btnToggleAllRows: document.getElementById('btnToggleAllRows'),
    btnExportCsv: document.getElementById('btnExportCsv'),
    btnResetDefaults: document.getElementById('btnResetDefaults'),

    btnAddCustomFund: document.getElementById('btnAddCustomFund'),
    customFundModal: document.getElementById('customFundModal'),
    customFundForm: document.getElementById('customFundForm'),
    btnCloseModal: document.getElementById('btnCloseModal'),
    btnCancelModal: document.getElementById('btnCancelModal')
  };

  // Formatters
  const fmtCurrency = new Intl.NumberFormat('tr-TR', {
    style: 'currency',
    currency: 'TRY',
    maximumFractionDigits: 0
  });

  const fmtCurrencyExact = new Intl.NumberFormat('tr-TR', {
    style: 'currency',
    currency: 'TRY',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });

  const fmtPct = (num, decimals = 2) =>
    `%${Number(num).toLocaleString('tr-TR', { minimumFractionDigits: decimals, maximumFractionDigits: decimals })}`;

  function fmtCompactTRY(val) {
    if (val >= 1_000_000) {
      return `${(val / 1_000_000).toLocaleString('tr-TR', { maximumFractionDigits: 2 })} M ₺`;
    }
    if (val >= 1_000) {
      return `${(val / 1_000).toLocaleString('tr-TR', { maximumFractionDigits: 0 })} B ₺`;
    }
    return `${Math.round(val)} ₺`;
  }

  function annualToMonthlyPct(annualPct) {
    return (Math.pow(1 + annualPct / 100, 1 / 12) - 1) * 100;
  }

  function monthlyToAnnualPct(monthlyPct) {
    return (Math.pow(1 + monthlyPct / 100, 12) - 1) * 100;
  }

  function getFundBaseMonthlyRate(fund) {
    if (state.rateBasis === 'custom') {
      return Number(state.customMonthlyRate) || 0;
    }
    if (state.rateBasis === 'annual1y') {
      return annualToMonthlyPct(Number(fund.annual1y) || 0);
    }
    return Number(fund.monthly1m) || 0;
  }

  function getEffectiveTaxRate() {
    if (state.taxOption === 'custom') {
      return clamp(Number(state.customTaxRate) || 0, 0, 50);
    }
    return clamp(Number(state.taxOption) || 0, 0, 50);
  }

  function clamp(val, min, max) {
    return Math.min(max, Math.max(min, val));
  }

  function getMonthLabel(monthIndex) {
    const baseDate = new Date(2026, 11, 1); // Aralık 2026
    const target = new Date(baseDate.getFullYear(), baseDate.getMonth() + monthIndex, 1);
    return target.toLocaleDateString('tr-TR', { month: 'short', year: 'numeric' });
  }

  // Projection for a single fund slice
  function simulateSingleFund({
    baseMonthlyRatePct,
    initialAmount,
    monthlyAdd,
    horizonMonths,
    annualStepUpPct,
    annualRateChangePct,
    taxRatePct
  }) {
    const rows = [];
    let grossBalance = initialAmount;
    let totalPrincipal = initialAmount;
    let totalAdded = 0;

    for (let m = 1; m <= horizonMonths; m++) {
      const yearIdx = Math.floor((m - 1) / 12);
      const startBalance = grossBalance;
      const addition = monthlyAdd * Math.pow(1 + annualStepUpPct / 100, yearIdx);
      const monthlyRatePct = Math.max(0, baseMonthlyRatePct + yearIdx * annualRateChangePct);

      const investedBase = startBalance + addition;
      const grossGain = investedBase * (monthlyRatePct / 100);
      grossBalance = investedBase + grossGain;

      totalPrincipal += addition;
      totalAdded += addition;

      const cumulativeGrossProfit = Math.max(0, grossBalance - totalPrincipal);
      const cumulativeTax = cumulativeGrossProfit * (taxRatePct / 100);
      const netBalance = grossBalance - cumulativeTax;

      rows.push({
        month: m,
        dateLabel: getMonthLabel(m),
        monthlyRatePct,
        startBalance,
        addition,
        grossGain,
        grossBalance,
        totalPrincipal,
        cumulativeTax,
        netBalance,
        netProfit: netBalance - totalPrincipal
      });
    }

    return {
      rows,
      finalNet: rows.length ? rows[rows.length - 1].netBalance : initialAmount,
      finalGross: rows.length ? rows[rows.length - 1].grossBalance : initialAmount,
      totalPrincipal,
      totalAdded,
      finalTax: rows.length ? rows[rows.length - 1].cumulativeTax : 0,
      finalNetProfit: rows.length ? rows[rows.length - 1].netProfit : 0
    };
  }

  // Projection for active mode (Single or Portfolio)
  function simulateActive() {
    const initialAmount = Math.max(0, Number(state.initialAmount) || 0);
    const monthlyAdd = Math.max(0, Number(state.monthlyAdd) || 0);
    const horizonMonths = clamp(Math.round(Number(state.horizonMonths) || 36), 1, 120);
    const annualStepUpPct = clamp(Number(state.annualStepUp) || 0, 0, 100);
    const annualRateChangePct = clamp(Number(state.annualRateChange) || 0, -5, 5);
    const taxRatePct = getEffectiveTaxRate();

    if (state.mode === 'single') {
      const fund = state.funds.find(f => f.id === state.selectedFundId) || state.funds[0];
      const baseMonthlyRatePct = getFundBaseMonthlyRate(fund);
      const sim = simulateSingleFund({
        baseMonthlyRatePct,
        initialAmount,
        monthlyAdd,
        horizonMonths,
        annualStepUpPct,
        annualRateChangePct,
        taxRatePct
      });
      return {
        ...sim,
        activeFunds: [{ fund, share: 1, baseMonthlyRatePct }]
      };
    }

    // Portfolio mode: simulate each weighted fund independently & sum
    const activeEntries = state.funds
      .map(fund => ({
        fund,
        rawWeight: Math.max(0, Number(state.weights[fund.id]) || 0)
      }))
      .filter(entry => entry.rawWeight > 0);

    const totalWeight = activeEntries.reduce((acc, e) => acc + e.rawWeight, 0);
    const effectiveEntries =
      totalWeight > 0
        ? activeEntries.map(e => ({ ...e, share: e.rawWeight / totalWeight }))
        : [{ fund: state.funds[0], rawWeight: 100, share: 1 }];

    const fundSims = effectiveEntries.map(entry => {
      const baseMonthlyRatePct = getFundBaseMonthlyRate(entry.fund);
      return {
        fund: entry.fund,
        share: entry.share,
        baseMonthlyRatePct,
        sim: simulateSingleFund({
          baseMonthlyRatePct,
          initialAmount: initialAmount * entry.share,
          monthlyAdd: monthlyAdd * entry.share,
          horizonMonths,
          annualStepUpPct,
          annualRateChangePct,
          taxRatePct
        })
      };
    });

    const rows = [];
    for (let i = 0; i < horizonMonths; i++) {
      let startBalance = 0;
      let addition = 0;
      let grossGain = 0;
      let grossBalance = 0;
      let totalPrincipal = 0;
      let cumulativeTax = 0;
      let netBalance = 0;
      let weightedMonthlyRate = 0;

      for (const fs of fundSims) {
        const r = fs.sim.rows[i];
        startBalance += r.startBalance;
        addition += r.addition;
        grossGain += r.grossGain;
        grossBalance += r.grossBalance;
        totalPrincipal += r.totalPrincipal;
        cumulativeTax += r.cumulativeTax;
        netBalance += r.netBalance;
        weightedMonthlyRate += r.monthlyRatePct * fs.share;
      }

      rows.push({
        month: i + 1,
        dateLabel: getMonthLabel(i + 1),
        monthlyRatePct: weightedMonthlyRate,
        startBalance,
        addition,
        grossGain,
        grossBalance,
        totalPrincipal,
        cumulativeTax,
        netBalance,
        netProfit: netBalance - totalPrincipal
      });
    }

    const last = rows[rows.length - 1];
    return {
      rows,
      finalNet: last.netBalance,
      finalGross: last.grossBalance,
      totalPrincipal: last.totalPrincipal,
      totalAdded: last.totalPrincipal - initialAmount,
      finalTax: last.cumulativeTax,
      finalNetProfit: last.netProfit,
      activeFunds: fundSims.map(fs => ({
        fund: fs.fund,
        share: fs.share,
        baseMonthlyRatePct: fs.baseMonthlyRatePct
      }))
    };
  }

  // Persistence
  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return structuredClone(DEFAULT_STATE);
      const parsed = JSON.parse(raw);
      return {
        ...structuredClone(DEFAULT_STATE),
        ...parsed,
        weights: { ...DEFAULT_STATE.weights, ...(parsed.weights || {}) },
        funds: Array.isArray(parsed.funds) && parsed.funds.length
          ? parsed.funds
          : DEFAULT_FUNDS.map(f => ({ ...f }))
      };
    } catch {
      return structuredClone(DEFAULT_STATE);
    }
  }

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore storage quota errors
    }
  }

  // Rendering
  function renderFundList() {
    el.fundList.innerHTML = '';

    state.funds.forEach(fund => {
      const isSelected =
        state.mode === 'single'
          ? state.selectedFundId === fund.id
          : (Number(state.weights[fund.id]) || 0) > 0;

      const card = document.createElement('div');
      card.className = `fund-item ${isSelected ? 'selected' : ''}`;
      card.dataset.fundId = fund.id;

      const activeMonthly = getFundBaseMonthlyRate(fund);
      const eqAnnual = monthlyToAnnualPct(activeMonthly);
      const tefasClass = fund.tefas === 'Açık' ? 'tefas-open' : 'tefas-closed';
      const tefasText = fund.tefas === 'Açık' ? "TEFAS'a Açık" : 'Banka Kanalı';

      card.innerHTML = `
        <div class="fund-top">
          <div class="fund-identity">
            <span class="fund-code-badge ${fund.badgeClass || 'badge-custom'}">${escapeHtml(fund.code)}</span>
            <div>
              <div class="fund-title">${escapeHtml(fund.name)}</div>
              <div class="fund-bank">${escapeHtml(fund.bank)} · Yön. Ücreti: ${fmtPct(fund.fee)}</div>
            </div>
          </div>
          <span class="tefas-pill ${tefasClass}">${tefasText}</span>
        </div>

        <div class="fund-metrics">
          <span class="metric-chip">1 Aylık: <strong>${fmtPct(fund.monthly1m)}</strong></span>
          <span class="metric-chip">1 Yıllık: <strong>${fmtPct(fund.annual1y)}</strong></span>
          <span class="metric-chip">Hesap Bazı: <strong>${fmtPct(activeMonthly)}/ay</strong> (~${fmtPct(eqAnnual, 1)}/yıl)</span>
        </div>

        <div class="fund-controls">
          <label class="fund-rate-edit" title="Bu fonun 1 aylık getiri oranını düzenle">
            <span>Aylık %:</span>
            <input type="number" step="0.01" min="0" max="30" value="${Number(fund.monthly1m).toFixed(2)}" data-rate-edit="${fund.id}" />
          </label>

          ${
            fund.custom
              ? `<button type="button" class="btn-delete-fund" data-delete-fund="${fund.id}">Sil</button>`
              : ''
          }

          ${
            state.mode === 'portfolio'
              ? `<label class="weight-control">
                  <span>Pay %:</span>
                  <input type="number" min="0" max="100" step="5" value="${Number(state.weights[fund.id]) || 0}" data-weight-edit="${fund.id}" />
                </label>`
              : ''
          }
        </div>
      `;

      // Select fund on card click (excluding input/button clicks)
      card.addEventListener('click', evt => {
        if (evt.target.closest('input, button')) return;
        if (state.mode === 'single') {
          state.selectedFundId = fund.id;
          saveState();
          renderAll();
        } else {
          const cur = Number(state.weights[fund.id]) || 0;
          state.weights[fund.id] = cur > 0 ? 0 : 25;
          saveState();
          renderAll();
        }
      });

      el.fundList.appendChild(card);
    });

    // Attach inline rate edit listeners
    el.fundList.querySelectorAll('[data-rate-edit]').forEach(input => {
      input.addEventListener('change', evt => {
        const id = evt.target.dataset.rateEdit;
        const fund = state.funds.find(f => f.id === id);
        if (!fund) return;
        const val = clamp(parseFloat(evt.target.value) || 0, 0, 30);
        fund.monthly1m = val;
        if (state.rateBasis === 'custom') {
          state.rateBasis = 'monthly1m';
          el.rateBasis.value = 'monthly1m';
        }
        saveState();
        renderAll();
      });
    });

    // Attach weight listeners
    el.fundList.querySelectorAll('[data-weight-edit]').forEach(input => {
      input.addEventListener('input', evt => {
        const id = evt.target.dataset.weightEdit;
        state.weights[id] = clamp(parseFloat(evt.target.value) || 0, 0, 100);
        saveState();
        updateWeightBadge();
        renderResultsOnly();
      });
    });

    // Delete custom fund listeners
    el.fundList.querySelectorAll('[data-delete-fund]').forEach(btn => {
      btn.addEventListener('click', evt => {
        const id = evt.target.dataset.deleteFund;
        state.funds = state.funds.filter(f => f.id !== id);
        delete state.weights[id];
        if (state.selectedFundId === id) {
          state.selectedFundId = state.funds[0].id;
        }
        saveState();
        renderAll();
      });
    });

    updateWeightBadge();
  }

  function updateWeightBadge() {
    if (state.mode !== 'portfolio') {
      el.portfolioWeightSummary.classList.add('hidden');
      return;
    }
    el.portfolioWeightSummary.classList.remove('hidden');
    const sum = state.funds.reduce((acc, f) => acc + (Number(state.weights[f.id]) || 0), 0);
    el.totalWeightBadge.textContent = `%${sum}`;
    if (Math.abs(sum - 100) > 0.01) {
      el.portfolioWeightSummary.classList.add('invalid');
      el.totalWeightBadge.textContent = `%${sum} (Orantılı normalize ediliyor)`;
    } else {
      el.portfolioWeightSummary.classList.remove('invalid');
    }
  }

  function renderBanner(sim) {
    const horizon = clamp(Math.round(Number(state.horizonMonths) || 36), 1, 120);
    const yearsStr = (horizon / 12).toLocaleString('tr-TR', { maximumFractionDigits: 1 });
    const taxPct = getEffectiveTaxRate();

    if (state.mode === 'single') {
      const { fund, baseMonthlyRatePct } = sim.activeFunds[0];
      const annualEq = monthlyToAnnualPct(baseMonthlyRatePct);
      el.activeFundBanner.innerHTML = `
        <div>
          <div class="banner-title">${escapeHtml(fund.code)} · ${escapeHtml(fund.name)}</div>
          <div class="banner-sub">${escapeHtml(fund.bank)} · ${horizon} Ay (${yearsStr} Yıl) Projeksiyonu · Stopaj: ${fmtPct(taxPct, 1)}</div>
        </div>
        <div class="banner-badges">
          <span class="banner-pill">Aylık Baz: ${fmtPct(baseMonthlyRatePct)}</span>
          <span class="banner-pill">Bileşik Yıllık: ${fmtPct(annualEq, 1)}</span>
          <span class="banner-pill">${fund.tefas === 'Açık' ? "TEFAS'a Açık" : 'Sadece Banka Kanalı'}</span>
        </div>
      `;
    } else {
      const summaryNames = sim.activeFunds
        .map(af => `${af.fund.code} (%${Math.round(af.share * 100)})`)
        .join(' + ');
      const avgMonthly = sim.activeFunds.reduce((acc, af) => acc + af.baseMonthlyRatePct * af.share, 0);
      el.activeFundBanner.innerHTML = `
        <div>
          <div class="banner-title">Karma Para Piyasası Portföyü (${sim.activeFunds.length} Fon)</div>
          <div class="banner-sub">${escapeHtml(summaryNames)} · ${horizon} Ay (${yearsStr} Yıl) · Stopaj: ${fmtPct(taxPct, 1)}</div>
        </div>
        <div class="banner-badges">
          <span class="banner-pill">Ağırlıklı Aylık: ${fmtPct(avgMonthly)}</span>
          <span class="banner-pill">Bileşik Yıllık: ${fmtPct(monthlyToAnnualPct(avgMonthly), 1)}</span>
        </div>
      `;
    }
  }

  function renderKPIs(sim) {
    const horizon = sim.rows.length;
    const lastRow = sim.rows[horizon - 1];
    const taxPct = getEffectiveTaxRate();
    const lastMonthNetGain = lastRow.grossGain * (1 - taxPct / 100);
    const growthRatio = sim.totalPrincipal > 0 ? sim.finalNet / sim.totalPrincipal : 1;

    el.kpiEndLabel.textContent = `${horizon}. Ay Sonu Net Fon Tutarı`;
    el.kpiNetFinal.textContent = fmtCurrency.format(sim.finalNet);
    el.kpiGrossFinal.textContent = `Brüt: ${fmtCurrency.format(sim.finalGross)}`;

    el.kpiTotalPrincipal.textContent = fmtCurrency.format(sim.totalPrincipal);
    el.kpiPrincipalBreakdown.textContent =
      `Başlangıç ${fmtCompactTRY(state.initialAmount)} + Ekleme ${fmtCompactTRY(sim.totalAdded)}`;

    el.kpiNetProfit.textContent = `+${fmtCurrency.format(sim.finalNetProfit)}`;
    el.kpiTaxPaid.textContent = `Tahmini Stopaj (%${taxPct}): ${fmtCurrency.format(sim.finalTax)}`;

    el.kpiPassiveLabel.textContent = `${horizon}. Aydaki Aylık Pasif Getiri`;
    el.kpiLastMonthGain.textContent = `${fmtCurrency.format(lastMonthNetGain)} / ay`;
    el.kpiMultiplier.textContent = `Ana Paraya Göre: ${growthRatio.toLocaleString('tr-TR', { maximumFractionDigits: 2 })}x`;

    el.chartSubtitle.textContent = `${horizon} aylık süreçte yatırılan ana para ve stopaj sonrası net bileşik getiri gelişimi`;
    el.compHorizonLabel.textContent = `${horizon} Ay`;
  }

  function renderChart(rows) {
    const svg = el.growthChart;
    const W = 860;
    const H = 320;
    const pad = { top: 20, right: 20, bottom: 38, left: 74 };
    const plotW = W - pad.left - pad.right;
    const plotH = H - pad.top - pad.bottom;

    const n = rows.length;
    const maxVal = Math.max(1000, ...rows.map(r => r.grossBalance)) * 1.06;

    const xAt = idx => (n <= 1 ? pad.left + plotW / 2 : pad.left + (idx / (n - 1)) * plotW);
    const yAt = val => pad.top + plotH - (val / maxVal) * plotH;

    // Grid lines (5 steps)
    let gridSvg = '';
    for (let i = 0; i <= 4; i++) {
      const val = (maxVal * i) / 4;
      const y = yAt(val);
      gridSvg += `
        <line x1="${pad.left}" y1="${y}" x2="${W - pad.right}" y2="${y}" stroke="#e2e8f0" stroke-dasharray="4 4" />
        <text x="${pad.left - 10}" y="${y + 4}" text-anchor="end" font-size="11" fill="#64748b">${fmtCompactTRY(val)}</text>
      `;
    }

    // X-axis labels (every 6 months or dynamically spaced)
    const step = n <= 12 ? 2 : n <= 36 ? 6 : 12;
    let xAxisSvg = '';
    rows.forEach((r, idx) => {
      if (idx === 0 || (r.month % step === 0) || idx === n - 1) {
        const x = xAt(idx);
        xAxisSvg += `<text x="${x}" y="${H - 12}" text-anchor="middle" font-size="11" fill="#64748b">${r.month}. Ay</text>`;
      }
    });

    const netPoints = rows.map((r, i) => `${xAt(i).toFixed(1)},${yAt(r.netBalance).toFixed(1)}`).join(' ');
    const grossPoints = rows.map((r, i) => `${xAt(i).toFixed(1)},${yAt(r.grossBalance).toFixed(1)}`).join(' ');
    const principalPoints = rows.map((r, i) => `${xAt(i).toFixed(1)},${yAt(r.totalPrincipal).toFixed(1)}`).join(' ');

    const netAreaPoints = `${xAt(0).toFixed(1)},${yAt(0).toFixed(1)} ${netPoints} ${xAt(n - 1).toFixed(1)},${yAt(0).toFixed(1)}`;
    const principalAreaPoints = `${xAt(0).toFixed(1)},${yAt(0).toFixed(1)} ${principalPoints} ${xAt(n - 1).toFixed(1)},${yAt(0).toFixed(1)}`;

    // Hover columns
    const colW = n <= 1 ? plotW : plotW / n;
    let hoverRects = '';
    rows.forEach((r, i) => {
      const cx = xAt(i);
      const rx = Math.max(pad.left, cx - colW / 2);
      hoverRects += `<rect class="chart-hit" data-idx="${i}" x="${rx.toFixed(1)}" y="${pad.top}" width="${colW.toFixed(1)}" height="${plotH}" fill="transparent" style="cursor:crosshair" />`;
    });

    svg.innerHTML = `
      <defs>
        <linearGradient id="gradNet" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#0f766e" stop-opacity="0.28" />
          <stop offset="100%" stop-color="#0f766e" stop-opacity="0.02" />
        </linearGradient>
        <linearGradient id="gradPrincipal" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#2563eb" stop-opacity="0.18" />
          <stop offset="100%" stop-color="#2563eb" stop-opacity="0.03" />
        </linearGradient>
      </defs>
      ${gridSvg}
      ${xAxisSvg}
      <polygon points="${netAreaPoints}" fill="url(#gradNet)" />
      <polygon points="${principalAreaPoints}" fill="url(#gradPrincipal)" />
      <polyline points="${grossPoints}" fill="none" stroke="#94a3b8" stroke-width="2" stroke-dasharray="5 4" />
      <polyline points="${principalPoints}" fill="none" stroke="#2563eb" stroke-width="2.2" />
      <polyline points="${netPoints}" fill="none" stroke="#0f766e" stroke-width="3" />
      <line id="hoverGuide" x1="0" y1="${pad.top}" x2="0" y2="${pad.top + plotH}" stroke="#0f172a" stroke-opacity="0.3" stroke-dasharray="3 3" visibility="hidden" />
      <circle id="hoverDotNet" r="5" fill="#0f766e" stroke="#fff" stroke-width="2" visibility="hidden" />
      <circle id="hoverDotPrincipal" r="4" fill="#2563eb" stroke="#fff" stroke-width="1.5" visibility="hidden" />
      ${hoverRects}
    `;

    const guide = svg.querySelector('#hoverGuide');
    const dotNet = svg.querySelector('#hoverDotNet');
    const dotPrincipal = svg.querySelector('#hoverDotPrincipal');

    function showTooltipAtIndex(idx) {
      const clampedIdx = clamp(idx, 0, rows.length - 1);
      const r = rows[clampedIdx];
      const cx = xAt(clampedIdx);
      const cyNet = yAt(r.netBalance);
      const cyPrin = yAt(r.totalPrincipal);

      guide.setAttribute('x1', cx);
      guide.setAttribute('x2', cx);
      guide.setAttribute('visibility', 'visible');

      dotNet.setAttribute('cx', cx);
      dotNet.setAttribute('cy', cyNet);
      dotNet.setAttribute('visibility', 'visible');

      dotPrincipal.setAttribute('cx', cx);
      dotPrincipal.setAttribute('cy', cyPrin);
      dotPrincipal.setAttribute('visibility', 'visible');

      el.chartTooltip.innerHTML = `
        <div><strong>${r.month}. Ay (${r.dateLabel})</strong></div>
        <div>Net Değer: <strong>${fmtCurrency.format(r.netBalance)}</strong></div>
        <div>Brüt Değer: ${fmtCurrency.format(r.grossBalance)}</div>
        <div>Ana Para: ${fmtCurrency.format(r.totalPrincipal)}</div>
        <div>Net Kazanç: +${fmtCurrency.format(r.netProfit)}</div>
      `;
      el.chartTooltip.classList.remove('hidden');

      const wrapRect = svg.getBoundingClientRect();
      const pctX = cx / W;
      const leftPx = pctX * wrapRect.width;
      const placeLeft = pctX > 0.65;
      el.chartTooltip.style.left = placeLeft ? `${Math.max(8, leftPx - 210)}px` : `${leftPx + 14}px`;
      el.chartTooltip.style.top = '18px';
    }

    function hideTooltip() {
      guide.setAttribute('visibility', 'hidden');
      dotNet.setAttribute('visibility', 'hidden');
      dotPrincipal.setAttribute('visibility', 'hidden');
      el.chartTooltip.classList.add('hidden');
    }

    svg.querySelectorAll('.chart-hit').forEach(rect => {
      rect.addEventListener('mouseenter', evt => {
        showTooltipAtIndex(Number(evt.target.dataset.idx));
      });
    });

    const handleTouch = evt => {
      if (!evt.touches || !evt.touches.length) return;
      const rect = svg.getBoundingClientRect();
      const touchX = evt.touches[0].clientX - rect.left;
      const svgX = (touchX / Math.max(1, rect.width)) * W;
      const ratio = (svgX - pad.left) / Math.max(1, plotW);
      const idx = Math.round(ratio * Math.max(0, rows.length - 1));
      showTooltipAtIndex(idx);
    };

    svg.addEventListener('touchstart', handleTouch, { passive: true });
    svg.addEventListener('touchmove', handleTouch, { passive: true });
    svg.addEventListener('mouseleave', hideTooltip);
  }

  function renderComparison() {
    const initialAmount = Math.max(0, Number(state.initialAmount) || 0);
    const monthlyAdd = Math.max(0, Number(state.monthlyAdd) || 0);
    const horizonMonths = clamp(Math.round(Number(state.horizonMonths) || 36), 1, 120);
    const annualStepUpPct = clamp(Number(state.annualStepUp) || 0, 0, 100);
    const annualRateChangePct = clamp(Number(state.annualRateChange) || 0, -5, 5);
    const taxRatePct = getEffectiveTaxRate();

    const results = state.funds.map(fund => {
      const rate =
        state.rateBasis === 'annual1y'
          ? annualToMonthlyPct(fund.annual1y)
          : fund.monthly1m; // Keep per-fund comparison meaningful even in custom mode
      const sim = simulateSingleFund({
        baseMonthlyRatePct: rate,
        initialAmount,
        monthlyAdd,
        horizonMonths,
        annualStepUpPct,
        annualRateChangePct,
        taxRatePct
      });
      return { fund, rate, sim };
    });

    results.sort((a, b) => b.sim.finalNet - a.sim.finalNet);
    const maxNet = Math.max(1, ...results.map(r => r.sim.finalNet));

    el.comparisonBars.innerHTML = results
      .map(({ fund, rate, sim }) => {
        const isActive =
          state.mode === 'single'
            ? state.selectedFundId === fund.id
            : (Number(state.weights[fund.id]) || 0) > 0;
        const totalWidth = (sim.finalNet / maxNet) * 100;
        const principalWidth = (sim.totalPrincipal / maxNet) * 100;

        return `
          <div class="comp-row ${isActive ? 'is-active' : ''}">
            <div class="comp-info">
              <strong>${escapeHtml(fund.code)} · ${escapeHtml(fund.bank)}</strong>
              <span>Aylık ${fmtPct(rate)} (${fund.tefas === 'Açık' ? 'TEFAS' : 'Banka İçi'})</span>
            </div>
            <div class="comp-track" title="Açık mavi: Ana Para | Yeşil: Net Toplam Tutar">
              <div class="comp-fill-total" style="width: ${totalWidth.toFixed(1)}%"></div>
              <div class="comp-fill-principal" style="width: ${principalWidth.toFixed(1)}%"></div>
            </div>
            <div class="comp-amount">
              <strong>${fmtCurrency.format(sim.finalNet)}</strong>
              <span>+${fmtCurrency.format(sim.finalNetProfit)} net kâr</span>
            </div>
          </div>
        `;
      })
      .join('');
  }

  function renderScheduleTable(rows) {
    lastSchedule = rows;
    const visibleRows = state.showAllRows
      ? rows
      : rows.filter(r => r.month <= 3 || r.month % 6 === 0 || r.month === rows.length);

    el.btnToggleAllRows.textContent = state.showAllRows
      ? 'Özet Görünüm (6 Aylık)'
      : `Tüm Ayları Göster (${rows.length} Ay)`;

    el.scheduleBody.innerHTML = visibleRows
      .map(r => {
        const isYearMark = r.month % 12 === 0;
        return `
          <tr class="${isYearMark ? 'year-milestone' : ''}">
            <td>${r.month}. Ay${isYearMark ? ` (${r.month / 12}. Yıl)` : ''}</td>
            <td>${r.dateLabel}</td>
            <td>${fmtPct(r.monthlyRatePct)}</td>
            <td>${fmtCurrency.format(r.startBalance)}</td>
            <td>+${fmtCurrency.format(r.addition)}</td>
            <td>+${fmtCurrency.format(r.grossGain)}</td>
            <td>-${fmtCurrency.format(r.cumulativeTax)}</td>
            <td><strong>${fmtCurrency.format(r.netBalance)}</strong></td>
          </tr>
        `;
      })
      .join('');
  }

  function syncControlInputs() {
    el.tabSingle.classList.toggle('active', state.mode === 'single');
    el.tabPortfolio.classList.toggle('active', state.mode === 'portfolio');
    el.tabSingle.setAttribute('aria-selected', state.mode === 'single');
    el.tabPortfolio.setAttribute('aria-selected', state.mode === 'portfolio');

    el.modeHint.textContent =
      state.mode === 'single'
        ? 'Aşağıdaki listeden bir para piyasası fonu seçin veya oranlarını kendi beklentinize göre düzenleyin.'
        : 'Portföyünüze eklemek istediğiniz fonlara pay (%) verin; sistem her fonu kendi getirisiyle ayrı ayrı bileşik hesaplar.';

    el.initialAmount.value = state.initialAmount;
    el.monthlyAdd.value = state.monthlyAdd;
    el.horizonMonths.value = state.horizonMonths;
    el.annualStepUp.value = state.annualStepUp;
    el.rateBasis.value = state.rateBasis;
    el.customMonthlyRate.value = state.customMonthlyRate;
    el.customRateVal.textContent = fmtPct(state.customMonthlyRate);
    el.customRateAnnualEq.textContent = `Yıllık bileşik: ~${fmtPct(monthlyToAnnualPct(state.customMonthlyRate), 1)}`;
    el.customRateBox.classList.toggle('hidden', state.rateBasis !== 'custom');

    el.taxRate.value = state.taxOption;
    el.customTaxInput.value = state.customTaxRate;
    el.customTaxBox.classList.toggle('hidden', state.taxOption !== 'custom');
    el.annualRateChange.value = state.annualRateChange;

    // Highlight active quick pills
    document.querySelectorAll('.quick-pills').forEach(group => {
      const targetId = group.dataset.target;
      const curVal = Number(state[targetId]);
      group.querySelectorAll('button').forEach(btn => {
        btn.classList.toggle('active-pill', Number(btn.dataset.val) === curVal);
      });
    });
  }

  function renderResultsOnly() {
    const sim = simulateActive();
    renderBanner(sim);
    renderKPIs(sim);
    renderChart(sim.rows);
    renderComparison();
    renderScheduleTable(sim.rows);
  }

  function renderAll() {
    syncControlInputs();
    renderFundList();
    renderResultsOnly();
  }

  // Export CSV
  function exportCsv() {
    if (!lastSchedule.length) return;
    const headers = [
      'Ay',
      'Tarih',
      'Aylik Oran (%)',
      'Donem Basi (TL)',
      'Aylik Ekleme (TL)',
      'Aylik Brut Getiri (TL)',
      'Toplam Ana Para (TL)',
      'Brut Bakiye (TL)',
      'Birikimli Stopaj (TL)',
      'Net Fon Tutari (TL)'
    ];
    const lines = [headers.join(';')];
    lastSchedule.forEach(r => {
      lines.push(
        [
          r.month,
          r.dateLabel,
          r.monthlyRatePct.toFixed(2).replace('.', ','),
          r.startBalance.toFixed(2).replace('.', ','),
          r.addition.toFixed(2).replace('.', ','),
          r.grossGain.toFixed(2).replace('.', ','),
          r.totalPrincipal.toFixed(2).replace('.', ','),
          r.grossBalance.toFixed(2).replace('.', ','),
          r.cumulativeTax.toFixed(2).replace('.', ','),
          r.netBalance.toFixed(2).replace('.', ',')
        ].join(';')
      );
    });

    const blob = new Blob(['\uFEFF' + lines.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `fon-projeksiyon-${state.horizonMonths}-ay.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  function escapeHtml(str) {
    return String(str)
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#39;');
  }

  // Event Bindings
  function bindEvents() {
    el.tabSingle.addEventListener('click', () => {
      state.mode = 'single';
      saveState();
      renderAll();
    });

    el.tabPortfolio.addEventListener('click', () => {
      state.mode = 'portfolio';
      saveState();
      renderAll();
    });

    const numericBindings = [
      ['initialAmount', 'initialAmount'],
      ['monthlyAdd', 'monthlyAdd'],
      ['horizonMonths', 'horizonMonths'],
      ['annualStepUp', 'annualStepUp'],
      ['annualRateChange', 'annualRateChange']
    ];

    numericBindings.forEach(([domKey, stateKey]) => {
      el[domKey].addEventListener('input', () => {
        state[stateKey] = parseFloat(el[domKey].value) || 0;
        saveState();
        syncControlInputs();
        renderResultsOnly();
      });
    });

    document.querySelectorAll('.quick-pills button').forEach(btn => {
      btn.addEventListener('click', () => {
        const target = btn.parentElement.dataset.target;
        state[target] = Number(btn.dataset.val);
        saveState();
        syncControlInputs();
        renderResultsOnly();
      });
    });

    el.rateBasis.addEventListener('change', () => {
      state.rateBasis = el.rateBasis.value;
      saveState();
      renderAll();
    });

    el.customMonthlyRate.addEventListener('input', () => {
      state.customMonthlyRate = parseFloat(el.customMonthlyRate.value) || 0;
      saveState();
      syncControlInputs();
      renderResultsOnly();
    });

    el.taxRate.addEventListener('change', () => {
      state.taxOption = el.taxRate.value;
      saveState();
      syncControlInputs();
      renderResultsOnly();
    });

    el.customTaxInput.addEventListener('input', () => {
      state.customTaxRate = parseFloat(el.customTaxInput.value) || 0;
      saveState();
      renderResultsOnly();
    });

    el.btnToggleAllRows.addEventListener('click', () => {
      state.showAllRows = !state.showAllRows;
      saveState();
      renderResultsOnly();
    });

    el.btnExportCsv.addEventListener('click', exportCsv);

    el.btnResetDefaults.addEventListener('click', () => {
      state = structuredClone(DEFAULT_STATE);
      saveState();
      renderAll();
    });

    // Modal
    const openModal = () => el.customFundModal.classList.remove('hidden');
    const closeModal = () => el.customFundModal.classList.add('hidden');

    el.btnAddCustomFund.addEventListener('click', openModal);
    el.btnCloseModal.addEventListener('click', closeModal);
    el.btnCancelModal.addEventListener('click', closeModal);
    el.customFundModal.addEventListener('click', evt => {
      if (evt.target === el.customFundModal) closeModal();
    });

    el.customFundForm.addEventListener('submit', evt => {
      evt.preventDefault();
      const code = document.getElementById('newFundCode').value.trim().toUpperCase();
      const bank = document.getElementById('newFundBank').value.trim();
      const name = document.getElementById('newFundName').value.trim();
      const monthly1m = parseFloat(document.getElementById('newFundMonthly').value) || 0;
      const annual1y = parseFloat(document.getElementById('newFundAnnual').value) || 0;
      const tefas = document.getElementById('newFundTefas').value;
      const fee = parseFloat(document.getElementById('newFundFee').value) || 0;

      if (!code || !name) return;

      const id = `${code}_${Date.now()}`;
      state.funds.push({
        id,
        code,
        name,
        bank: bank || 'Özel Kurum',
        badgeClass: 'badge-custom',
        tefas,
        monthly1m,
        annual1y,
        fee,
        custom: true
      });
      state.selectedFundId = id;
      state.weights[id] = 20;
      saveState();
      el.customFundForm.reset();
      closeModal();
      renderAll();
    });
  }

  // PWA & Mobile Navigation
  function initPwaAndMobileNav() {
    if ('serviceWorker' in navigator && location.protocol.startsWith('http')) {
      window.addEventListener('load', () => {
        navigator.serviceWorker.register('./sw.js').catch(() => {});
      });
    }

    let deferredPrompt = null;
    const btnInstall = document.getElementById('btnInstallPwa');
    window.addEventListener('beforeinstallprompt', evt => {
      evt.preventDefault();
      deferredPrompt = evt;
      if (btnInstall) btnInstall.classList.remove('hidden');
    });

    if (btnInstall) {
      btnInstall.addEventListener('click', async () => {
        if (!deferredPrompt) return;
        deferredPrompt.prompt();
        await deferredPrompt.userChoice;
        deferredPrompt = null;
        btnInstall.classList.add('hidden');
      });
    }

    const navItems = document.querySelectorAll('.mobile-nav-item');
    navItems.forEach(item => {
      item.addEventListener('click', () => {
        navItems.forEach(n => n.classList.remove('active'));
        item.classList.add('active');
      });
    });
  }

  // Initialize
  bindEvents();
  initPwaAndMobileNav();
  renderAll();
})();

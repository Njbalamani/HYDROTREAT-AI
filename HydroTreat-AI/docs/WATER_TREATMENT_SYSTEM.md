# Water Treatment System

## Scope

HYDROTREAT AI models a municipal wastewater treatment and water reclamation train. The seeded facility, `RWP-01 Riverside Water Reclamation Facility`, has a design capacity of 45,000 m3/day.

The platform models treatment stages, process units, measurements, operating records, targets, calculations, and workflows. It does not perform hydraulic, biological, chemical, filtration, or disinfection simulation.

## Treatment Train

```mermaid
flowchart LR
  INLET[Inlet and Screening] --> PRIMARY[Primary Treatment]
  PRIMARY --> BIO[Biological Treatment]
  BIO --> AER[Aeration]
  AER --> CLAR[Secondary Clarification]
  CLAR --> FILT[Tertiary Filtration]
  FILT --> UV[UV Disinfection]
  CLAR --> SLUDGE[Sludge Processing]
  SLUDGE --> DEWATER[Dewatering]
```

## Stage Reference

| Stage | Type | Seeded Target | Implemented Role |
| --- | --- | --- | --- |
| Inlet and Screening | `INLET_SCREENING` | 10% | Influent flow and screening metadata; flow and water-quality sensors |
| Primary Treatment | `PRIMARY_TREATMENT` | 35% | Primary clarifier unit and process records |
| Biological Treatment | `BIOLOGICAL_TREATMENT` | 75% | Anoxic/anaerobic reactor metadata |
| Aeration | `AERATION` | 90% | Two aeration basins, DO sensors, blower assets |
| Secondary Clarification | `SECONDARY_CLARIFICATION` | 95% | Clarifier unit and sludge-path link |
| Tertiary Filtration | `FILTRATION` | 96% | Filter bank metadata and unit status |
| UV Disinfection | `DISINFECTION` | 99% | UV channel metadata and effluent sensors |
| Sludge Processing | `SLUDGE_PROCESSING` | 60% | Thickener, dewatering press, sludge records |

Targets are demonstration metadata. They are not design guarantees or permit requirements.

## Process Units

| Tag | Unit | Stage | Metadata |
| --- | --- | --- | --- |
| `U-SCREEN` | Inlet Screening Unit | Inlet | Bar spacing and grit classifiers |
| `U-PRIMARY` | Primary Clarifier | Primary | Diameter and scraper drive |
| `U-BIO` | Anoxic / Anaerobic Reactor | Biological | Zones and mixers |
| `U-AER-01` | Aeration Basin A | Aeration | Diffusers and DO setpoint |
| `U-AER-02` | Aeration Basin B | Aeration | Diffusers and DO setpoint |
| `U-CLAR-01` | Secondary Clarifier | Clarification | Diameter and RAS ratio |
| `U-FILT` | Tertiary Filter Bank | Filtration | Dual media and unit count |
| `U-UV` | UV Disinfection Channel | Disinfection | Lamp count and dose metadata |
| `U-THICK` | Sludge Thickener | Sludge | Gravity belt and capture metadata |
| `U-DEWATER` | Dewatering Press | Sludge | Screw presses and cake solids |

## Implemented Treatment Logic

### Removal Efficiency

```text
removal % = clamp(((influent - effluent) / influent) * 100, -100, 100)
```

Returns null for missing, non-finite, or non-positive influent values. Values are rounded to two decimals.

### Limit Evaluation

A configured rule can define a minimum, maximum, or both. Missing values or rules produce `UNKNOWN`. A value outside the configured bounds produces `EXCEEDED`.

### Performance Index

```text
(COD removal * 0.45 + BOD removal * 0.35 + TSS removal * 0.20)
```

Available terms are reweighted if one is missing. The index is an operational heuristic, not a regulatory score.

### Equipment Failure Risk

```text
condition risk * 0.45
+ runtime risk * 0.20
+ maintenance-age risk * 0.20
+ open work-order risk * 0.15
```

The result is a 0 to 1 prioritisation score. It is transparent and heuristic, not a certified predictive-maintenance model.

## Sensors and Parameters

Implemented measurement types include pH, temperature, turbidity, dissolved oxygen, conductivity, flow, COD, BOD, TSS, ammonia nitrogen, nitrate nitrogen, ORP, residual chlorine, sludge level, and energy.

The seeded sensors cover:

- pH at inlet and effluent
- Aeration temperature
- Two dissolved-oxygen points
- Effluent turbidity
- Inlet conductivity
- Influent and effluent flow
- Influent and effluent COD
- Influent BOD
- Effluent TSS
- Effluent ammonia nitrogen
- Aeration energy

## Treatment Monitoring

The dashboard and process pages expose:

- current influent/effluent flow;
- pH;
- influent/effluent COD, BOD, and TSS;
- dissolved oxygen;
- energy and chemical dose;
- COD, BOD, and TSS removal;
- composite performance index;
- recent sensor history;
- alerts and maintenance risk.

## Alerts

Alerts can be raised for:

- sensor values outside configured valid range;
- high equipment failure risk;
- workflow events;
- operational conditions represented by alert records.

Alerts are stored and acknowledged in the application. No SMS, email, pager, or webhook delivery is implemented.

## Not Implemented

- Reverse osmosis
- Membrane bioreactor
- Membrane fouling or flux monitoring
- Chemical coagulation/flocculation dosing control
- Filtration backwash optimization
- UV dose calculation
- Hydraulic or biological process simulation
- Automatic process control
- Permit compliance certification

## Engineering Boundary

The treatment train is a software model driven by database metadata and synthetic measurements. Any use for design, operation, or environmental reporting requires independent engineering validation.

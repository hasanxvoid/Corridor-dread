// NIGHTMARE PARTY — 4 Distinct Playable 3D Survivors & Player Controller Data

window.NP_SURVIVORS = [
  {
    id: 'ethan',
    name: 'ETHAN COLE',
    role: 'INVESTIGATOR',
    outfit: 'Weathered Trench Coat',
    portrait: 'assets/images/scenes/ethan_portrait.jpg',
    perk: 'Balanced Stamina & Flashlight Battery',
    skinCol: [0.80, 0.63, 0.50],
    hairCol: [0.12, 0.09, 0.07],
    coatCol: [0.22, 0.17, 0.13],
    pantsCol: [0.13, 0.16, 0.21],
    accentCol: [0.68, 0.55, 0.30],
    stats: { speed: 4.5, sprint: 7.2, maxStamina: 100, staminaRegen: 16, batteryDrain: 0.9 }
  },
  {
    id: 'maya',
    name: 'MAYA VANCE',
    role: 'PARANORMAL JOURNALIST',
    outfit: 'Olive Field Jacket & Bodycam Rig',
    portrait: 'assets/images/scenes/survivor_maya.jpg',
    perk: '+25% Longer Battery & Wide Beam',
    skinCol: [0.76, 0.58, 0.45],
    hairCol: [0.09, 0.07, 0.06],
    coatCol: [0.20, 0.26, 0.19],
    pantsCol: [0.16, 0.15, 0.14],
    accentCol: [0.88, 0.22, 0.18],
    stats: { speed: 4.65, sprint: 7.35, maxStamina: 105, staminaRegen: 17, batteryDrain: 0.65 }
  },
  {
    id: 'marcus',
    name: 'DETECTIVE MARCUS',
    role: 'HOMICIDE DETECTIVE',
    outfit: 'Navy Tactical Jacket & Heavy Maglite',
    portrait: 'assets/images/scenes/survivor_marcus.jpg',
    perk: '+35% Tougher & Calmer Pulse',
    skinCol: [0.46, 0.31, 0.22],
    hairCol: [0.07, 0.06, 0.06],
    coatCol: [0.12, 0.16, 0.24],
    pantsCol: [0.10, 0.12, 0.16],
    accentCol: [0.88, 0.72, 0.25],
    stats: { speed: 4.4, sprint: 7.0, maxStamina: 100, staminaRegen: 15, batteryDrain: 0.85, extraAmmo: 2, damageMult: 0.72 }
  },
  {
    id: 'elena',
    name: 'ELENA CROSS',
    role: 'NIGHT-SHIFT NURSE',
    outfit: 'Teal Scrubs & Weathered Hoodie',
    portrait: 'assets/images/scenes/survivor_elena.jpg',
    perk: 'Fastest Stamina Recovery (+45%)',
    skinCol: [0.86, 0.70, 0.58],
    hairCol: [0.34, 0.20, 0.11],
    coatCol: [0.11, 0.33, 0.36],
    pantsCol: [0.12, 0.27, 0.31],
    accentCol: [0.82, 0.85, 0.88],
    stats: { speed: 4.75, sprint: 7.55, maxStamina: 115, staminaRegen: 23, batteryDrain: 0.88 }
  }
];

window.NP_getSurvivor = (id) => window.NP_SURVIVORS.find(s => s.id === id) || window.NP_SURVIVORS[0];

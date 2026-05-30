export interface Card {
  id: string;
  name: string;
  supertype: 'Pokémon' | 'Trainer' | 'Energy';
  subtypes: string[];
  hp?: number;
  types?: string[];
  rules?: string[];
  attacks?: Attack[];
  weaknesses?: Weakness[];
  resistances?: Resistance[];
  retreatCost?: string[];
  imageUrlSmall: string;
  imageUrlLarge: string;
}

export interface Attack {
  name: string;
  cost: string[];
  damage: string;
  text: string;
}

export interface Weakness {
  type: string;
  value: string;
}

export interface Resistance {
  type: string;
  value: string;
}

export interface CardFilters {
  name?: string;
  supertype?: string;
  type?: string;
  stage?: string;
}

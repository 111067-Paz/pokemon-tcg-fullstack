export interface Card {
  id: string;
  apiId?: string;
  name: string;
  supertype: 'POKEMON' | 'TRAINER' | 'ENERGY' | string;
  subtypes: string[];
  hp?: number;
  stage?: string;
  pokemonType?: string;
  energyType?: string;
  trainerSubtype?: string;
  isEx?: boolean;
  isMega?: boolean;
  retreatCost?: number;
  weakness?: string;
  weaknessMult?: number;
  resistance?: string;
  resistanceValue?: number;
  evolvesFrom?: string | null;
  attacks?: Attack[];
  abilities?: Ability[];
  effectText?: string;
  imageUrlSmall: string;
  imageUrlLarge: string;
}

export interface Attack {
  id?: number;
  name: string;
  baseDamage?: number;
  energyCost: string[];
  effectText?: string;
}

export interface Ability {
  id?: number;
  name: string;
  abilityType?: string;
  effectText?: string;
  optional?: boolean;
}

export interface CardFilters {
  name?: string;
  supertype?: string;
  type?: string;
  stage?: string;
}

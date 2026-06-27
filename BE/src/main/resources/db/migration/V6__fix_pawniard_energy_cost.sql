-- Fix energy cost for Pawniard's Cut Down attack (xy1-81)
-- It should be COLORLESS instead of METAL to match the official card
UPDATE attack_energy_costs
SET energy_type = 'COLORLESS'
WHERE energy_type = 'METAL'
  AND attack_id IN (
      SELECT a.id
      FROM attacks a
      JOIN cards c ON a.pokemon_card_id = c.id
      WHERE c.api_id = 'xy1-81'
        AND (a.name = 'Cut Down' OR a.name = 'Reducir' OR a.name = 'Recorte')
  );

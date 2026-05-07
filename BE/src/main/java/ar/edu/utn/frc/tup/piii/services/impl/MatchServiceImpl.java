package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.CreateMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.JoinMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.mapper.MatchMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Implementation of MatchService.
 * 
 * <p>This service handles all match-related business logic including creating matches,
 * joining matches, and retrieving match information.</p>
 * 
 * <p>TODO: Update implementation to handle proper user context when User/Deck entities are implemented</p>
 */
@Service
public class MatchServiceImpl implements MatchService {

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private MatchMapper matchMapper;

    @Override
    public MatchDTO createMatch(CreateMatchRequest request) {
        // Create a new match entity with WAITING status and player1Id set
        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setStatus(MatchStatus.WAITING);
        // In a real implementation, we would get the player ID from the authenticated user
        // For now, setting to null as placeholder - this will be updated when user context is available
        matchEntity.setPlayer1Id(null); // Will be set when player joins
        matchEntity.setPlayer2Id(null);
        matchEntity.setDeck1Id(request.deckId());
        matchEntity.setDeck2Id(null);
        
        // Save and return the created match
        MatchEntity savedEntity = matchRepository.save(matchEntity);
        return matchMapper.toDTO(savedEntity);
    }

    @Override
    public MatchDTO joinMatch(JoinMatchRequest request) {
        // Find the first available match (WAITING status with null player2Id)
        List<MatchEntity> availableMatches = matchRepository.findAvailableMatches();
        
        if (availableMatches.isEmpty()) {
            throw new IllegalStateException("No available matches to join");
        }
        
        // Take the first available match
        MatchEntity matchEntity = availableMatches.get(0);
        
        // Check if the match is already full (should not happen due to query, but just in case)
        if (matchEntity.getPlayer2Id() != null) {
            throw new IllegalStateException("Match is already full");
        }
        
        // Update the match with player2 info
        // In a real implementation, we would get the player ID from the authenticated user
        // For now, setting to null as placeholder - this will be updated when user context is available
        matchEntity.setPlayer2Id(null); // Will be set by caller (we don't have user context yet)
        matchEntity.setDeck2Id(request.deckId());
        
        // If both players are now set, transition to SETUP status
        if (matchEntity.getPlayer1Id() != null && matchEntity.getPlayer2Id() != null) {
            matchEntity.setStatus(MatchStatus.SETUP);
        }
        
        // Save and return the updated match
        MatchEntity savedEntity = matchRepository.save(matchEntity);
        return matchMapper.toDTO(savedEntity);
    }

    @Override
    public MatchDTO getMatch(Long matchId) {
        MatchEntity matchEntity = matchRepository.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("Match not found with ID: " + matchId));
        return matchMapper.toDTO(matchEntity);
    }

    @Override
    public List<LobbyMatchDTO> getAvailableMatches() {
        return matchRepository.findAvailableMatches().stream()
                .map(matchMapper::toLobbyDTO)
                .collect(Collectors.toList());
    }
}
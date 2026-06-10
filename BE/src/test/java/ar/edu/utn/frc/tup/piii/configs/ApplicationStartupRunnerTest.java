package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationStartupRunnerTest {

  @Mock
  private CardCacheService cardCacheService;

  @Mock
  private CardRepository cardRepository;

  @Mock
  private ApplicationArguments applicationArguments;

  @InjectMocks
  private ApplicationStartupRunner startupRunner;

  @Test
  @DisplayName("run: imports default set when cache is empty")
  void run_repositoryEmpty_importsDefaultSet() {
    // GIVEN
    when(cardCacheService.isCacheEmpty()).thenReturn(true);

    // WHEN
    startupRunner.run(applicationArguments);

    // THEN
    verify(cardCacheService, times(1)).isCacheEmpty();
    verify(cardCacheService, times(1)).loadCardsFromApi("xy1");
  }

  @Test
  @DisplayName("run: skips import when cache is not empty")
  void run_repositoryNotEmpty_skipsImport() {
    // GIVEN
    when(cardCacheService.isCacheEmpty()).thenReturn(false);
    when(cardRepository.findAll()).thenReturn(List.of());

    // WHEN
    startupRunner.run(applicationArguments);

    // THEN
    verify(cardCacheService, times(1)).isCacheEmpty();
    verify(cardCacheService, never()).loadCardsFromApi(anyString());
    verify(cardRepository, times(1)).findAll();
  }

  @Test
  @DisplayName("run: handles exception without propagating")
  void run_exceptionHandled_noThrow() {
    // GIVEN
    when(cardCacheService.isCacheEmpty()).thenThrow(new RuntimeException("DB error"));

    // WHEN
    startupRunner.run(applicationArguments);

    // THEN
    verify(cardCacheService, times(1)).isCacheEmpty();
    verify(cardCacheService, never()).loadCardsFromApi(anyString());
  }
}

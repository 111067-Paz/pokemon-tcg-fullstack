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
  private ApplicationArguments applicationArguments;

  @InjectMocks
  private ApplicationStartupRunner startupRunner;

  @Test
  @DisplayName("run: imports default set when cache is empty")
  void run_repositoryEmpty_importsDefaultSet() {
    // GIVEN
    when(cardCacheService.isSetIncomplete("xy1", 146)).thenReturn(true);

    // WHEN
    startupRunner.run(applicationArguments);

    // THEN
    verify(cardCacheService, times(1)).isSetIncomplete("xy1", 146);
    verify(cardCacheService, times(1)).loadCardsFromApi("xy1");
  }

  @Test
  @DisplayName("run: skips import when cache is not empty")
  void run_repositoryNotEmpty_skipsImport() {
    // GIVEN
    when(cardCacheService.isSetIncomplete("xy1", 146)).thenReturn(false);

    // WHEN
    startupRunner.run(applicationArguments);

    // THEN
    verify(cardCacheService, times(1)).isSetIncomplete("xy1", 146);
    verify(cardCacheService, never()).loadCardsFromApi(anyString());
  }

  @Test
  @DisplayName("run: handles exception without propagating")
  void run_exceptionHandled_noThrow() {
    // GIVEN
    when(cardCacheService.isSetIncomplete("xy1", 146)).thenThrow(new RuntimeException("DB error"));

    // WHEN
    startupRunner.run(applicationArguments);

    // THEN
    verify(cardCacheService, times(1)).isSetIncomplete("xy1", 146);
    verify(cardCacheService, never()).loadCardsFromApi(anyString());
  }
}

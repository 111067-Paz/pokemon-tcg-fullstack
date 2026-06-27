package ar.edu.utn.frc.tup.piii.external;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PokemonTcgApiClientTest {

  @Mock
  private RestTemplate restTemplate;

  @InjectMocks
  private PokemonTcgApiClient client;

  @Test
  @DisplayName("getCardsBySet returns empty list when response is null")
  void getCardsBySet_responseNull_returnsEmpty() {
    // GIVEN
    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class))).thenReturn(null);

    // WHEN
    List<PokemonTcgCardResponse> result = client.getCardsBySet("xy1");

    // THEN
    assertNotNull(result);
    assertTrue(result.isEmpty());
    verify(restTemplate, times(1)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }

  @Test
  @DisplayName("getCardsBySet returns empty list when data is null")
  void getCardsBySet_dataNull_returnsEmpty() {
    // GIVEN
    PokemonTcgApiResponse response = PokemonTcgApiResponse.builder().data(null).build();
    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class))).thenReturn(response);

    // WHEN
    List<PokemonTcgCardResponse> result = client.getCardsBySet("xy1");

    // THEN
    assertNotNull(result);
    assertTrue(result.isEmpty());
    verify(restTemplate, times(1)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }

  @Test
  @DisplayName("getCardsBySet returns empty list when data is empty")
  void getCardsBySet_dataEmpty_returnsEmpty() {
    // GIVEN
    PokemonTcgApiResponse response = PokemonTcgApiResponse.builder().data(List.of()).build();
    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class))).thenReturn(response);

    // WHEN
    List<PokemonTcgCardResponse> result = client.getCardsBySet("xy1");

    // THEN
    assertNotNull(result);
    assertTrue(result.isEmpty());
    verify(restTemplate, times(1)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }

  @Test
  @DisplayName("getCardsBySet paginates until totalCount reached")
  void getCardsBySet_paginatesUntilTotalCountReached() {
    // GIVEN
    PokemonTcgCardResponse card1 = PokemonTcgCardResponse.builder().id("c-1").build();
    PokemonTcgCardResponse card2 = PokemonTcgCardResponse.builder().id("c-2").build();

    PokemonTcgApiResponse response1 = PokemonTcgApiResponse.builder()
            .data(List.of(card1))
            .pageSize(1)
            .totalCount(2)
            .build();

    PokemonTcgApiResponse response2 = PokemonTcgApiResponse.builder()
            .data(List.of(card2))
            .pageSize(1)
            .totalCount(2)
            .build();

    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class)))
            .thenReturn(response1)
            .thenReturn(response2);

    // WHEN
    List<PokemonTcgCardResponse> result = client.getCardsBySet("xy1");

    // THEN
    assertEquals(2, result.size());
    assertEquals("c-1", result.get(0).getId());
    assertEquals("c-2", result.get(1).getId());
    verify(restTemplate, times(2)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }

  @Test
  @DisplayName("getCardsBySet throws ExternalServiceException when RestTemplate throws exception")
  void getCardsBySet_restTemplateThrows_throwsExternalServiceException() {
    // GIVEN
    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class)))
            .thenThrow(new RuntimeException("Network error"));

    // WHEN & THEN
    assertThrows(ar.edu.utn.frc.tup.piii.exceptions.ExternalServiceException.class, () -> {
        client.getCardsBySet("xy1");
    });
    verify(restTemplate, times(1)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }

  @Test
  @DisplayName("getCardsBySet retries on transient ResourceAccessException and succeeds")
  void getCardsBySet_transientNetworkError_retriesAndSucceeds() {
    // GIVEN: first attempt times out, second attempt succeeds
    PokemonTcgCardResponse card = PokemonTcgCardResponse.builder().id("c-1").build();
    PokemonTcgApiResponse response = PokemonTcgApiResponse.builder()
            .data(List.of(card))
            .pageSize(null)
            .totalCount(null)
            .build();

    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class)))
            .thenThrow(new ResourceAccessException("Connection timed out"))
            .thenReturn(response);

    // WHEN
    List<PokemonTcgCardResponse> result = client.getCardsBySet("xy1");

    // THEN
    assertEquals(1, result.size());
    assertEquals("c-1", result.get(0).getId());
    verify(restTemplate, times(2)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }

  @Test
  @DisplayName("getCardsBySet retries on transient HttpServerErrorException (5xx) and succeeds")
  void getCardsBySet_transientServerError_retriesAndSucceeds() {
    // GIVEN: first attempt gets a 503, second attempt succeeds
    PokemonTcgCardResponse card = PokemonTcgCardResponse.builder().id("c-1").build();
    PokemonTcgApiResponse response = PokemonTcgApiResponse.builder()
            .data(List.of(card))
            .pageSize(null)
            .totalCount(null)
            .build();

    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class)))
            .thenThrow(new HttpServerErrorException(HttpStatus.SERVICE_UNAVAILABLE))
            .thenReturn(response);

    // WHEN
    List<PokemonTcgCardResponse> result = client.getCardsBySet("xy1");

    // THEN
    assertEquals(1, result.size());
    verify(restTemplate, times(2)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }

  @Test
  @DisplayName("getCardsBySet exhausts retries on persistent transient error and wraps in ExternalServiceException")
  void getCardsBySet_persistentTransientError_exhaustsRetriesAndThrows() {
    // GIVEN: every attempt times out
    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class)))
            .thenThrow(new ResourceAccessException("Connection timed out"));

    // WHEN & THEN
    assertThrows(ar.edu.utn.frc.tup.piii.exceptions.ExternalServiceException.class, () -> {
        client.getCardsBySet("xy1");
    });
    verify(restTemplate, times(3)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }

  @Test
  @DisplayName("getCardsBySet stops paginating when pageSize or totalCount is null")
  void getCardsBySet_nullPageSizeOrTotalCount_stopsPaginating() {
    // GIVEN
    PokemonTcgCardResponse card = PokemonTcgCardResponse.builder().id("c-1").build();
    PokemonTcgApiResponse response = PokemonTcgApiResponse.builder()
            .data(List.of(card))
            .pageSize(null)
            .totalCount(null)
            .build();

    when(restTemplate.getForObject(anyString(), eq(PokemonTcgApiResponse.class))).thenReturn(response);

    // WHEN
    List<PokemonTcgCardResponse> result = client.getCardsBySet("xy1");

    // THEN
    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals("c-1", result.get(0).getId());
    verify(restTemplate, times(1)).getForObject(anyString(), eq(PokemonTcgApiResponse.class));
  }
}


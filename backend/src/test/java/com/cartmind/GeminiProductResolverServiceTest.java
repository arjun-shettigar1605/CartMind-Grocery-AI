package com.cartmind;
import com.cartmind.ai.GeminiClient;
import com.cartmind.ai.GeminiProductResolverService;
import com.cartmind.dto.CartPreviewDto;
import com.cartmind.dto.GroceryItemDto;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import com.cartmind.exception.AiExtractionException;


@ExtendWith(MockitoExtension.class)
class GeminiProductResolverServiceTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Mock
    GeminiClient gemini;
    @InjectMocks
    GeminiProductResolverService resolver;

    private GroceryItemDto item(String name, String qty, int count) {
        GroceryItemDto i = new GroceryItemDto();
        i.setName(name);
        i.setQuantity(qty);
        i.setCount(count);
        i.setSearchQuery(name.toLowerCase());
        return i;
    }

    private JsonNode searchTurn() {
        return mapper.readTree("""
                {"candidates":[{"content":{"role":"model","parts":[
                  {"functionCall":{"name":"search_products","args":{"query":"milk"}}}]}}]}""");
    }

    private JsonNode submitTurn(String spinId, String skuId, int qty) {
        return mapper.readTree("""
                {"candidates":[{"content":{"role":"model","parts":[
                  {"functionCall":{"name":"submit_selection","args":{
                    "selections":[{"requestedName":"Milk","spinId":"%s","skuId":"%s","quantity":%d}],
                    "unavailable":[]}}}]}}]}""".formatted(spinId, skuId, qty));
    }

    private final JsonNode swiggyResult = JsonMapper.builder().build().readTree("""
            {"products":[{"displayName":"Amul Taaza Milk","inStock":true,"isAvail":true,"isPromoted":false,
              "variations":[{"spinId":"S1","skuId":"K1","quantityDescription":"1 L",
                "isInStockAndAvailable":true,"maxQuantity":5,"price":{"offerPrice":70}}]}]}""");

    @Test
    void resolvesValidSelection() {
        when(gemini.generateContent(any())).thenReturn(searchTurn(), submitTurn("S1", "K1", 2));

        CartPreviewDto result = resolver.resolve(List.of(item("Milk", "2 litres", 1)), q -> swiggyResult);

        assertThat(result.matched()).hasSize(1);
        assertThat(result.matched().get(0).spinId()).isEqualTo("S1");
        assertThat(result.matched().get(0).lineTotal()).isEqualTo(140.0);
        assertThat(result.unmatched()).isEmpty();
    }

    @Test
    void ignoresProductThatWasNeverInSearchResults() {
        when(gemini.generateContent(any())).thenReturn(searchTurn(), submitTurn("FAKE", "FAKE", 1));

        CartPreviewDto result = resolver.resolve(List.of(item("Milk", "1 litre", 1)), q -> swiggyResult);

        assertThat(result.matched()).isEmpty();
        assertThat(result.unmatched()).containsExactly("Milk");
    }

    @Test
    void capsQuantityAtVariationMaximum() {
        when(gemini.generateContent(any())).thenReturn(searchTurn(), submitTurn("S1", "K1", 99));

        CartPreviewDto result = resolver.resolve(List.of(item("Milk", "1", 99)), q -> swiggyResult);

        assertThat(result.matched().get(0).quantity()).isEqualTo(5);
    }

    @Test
    void failsWhenModelReturnsNoFunctionCall() {
        when(gemini.generateContent(any())).thenReturn(mapper.readTree(
                "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"hello\"}]}}]}"));

        assertThatThrownBy(() -> resolver.resolve(List.of(item("Milk", "1", 1)), q -> swiggyResult))
                .isInstanceOf(AiExtractionException.class);
    }
}
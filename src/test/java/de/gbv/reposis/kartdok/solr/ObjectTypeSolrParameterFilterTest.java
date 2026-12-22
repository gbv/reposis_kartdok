package de.gbv.reposis.kartdok.solr;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.Test;
import org.mockito.ArgumentCaptor;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

public class ObjectTypeSolrParameterFilterTest {

    @Test
    public void testResultList() throws Exception {
        assertFilterQueries(filter(mockRequest("/select", Map.of())), "objectType:mods");
    }

    @Test
    public void testExistingFilterQueriesAreKept() throws Exception {
        HttpServletRequest request = mockRequest("/select", Map.of("fq", new String[] { "a:1", "b:2" }));

        assertFilterQueries(filter(request), "a:1", "b:2", "objectType:mods");
    }

    @Test
    public void testFilterQueryIsNotRepeated() throws Exception {
        HttpServletRequest request = mockRequest("/select", Map.of("fq", new String[] { "objectType:mods", "a:1" }));

        assertFilterQueries(filter(request), "objectType:mods", "a:1");
    }

    @Test
    public void testExport() throws Exception {
        HttpServletRequest request = mockRequest("/select", Map.of("XSL.Transformer", new String[] { "solr2csv" }));

        assertFilterQueries(filter(request), "objectType:mods");
    }

    @Test
    public void testRawResponsesAreNotChanged() throws Exception {
        assertNotChanged(mockRequest("/select", Map.of("wt", new String[] { "json" })));
        assertNotChanged(mockRequest("/select", Map.of("XSL.Style", new String[] { "xml" })));
        assertNotChanged(mockRequest("/select", Map.of("core", new String[] { "classification" })));
    }

    @Test
    public void testOtherHandlersAreNotChanged() throws Exception {
        assertNotChanged(mockRequest("/find", Map.of()));
        assertNotChanged(mockRequest(null, Map.of()));
    }

    private static void assertNotChanged(HttpServletRequest request) throws Exception {
        assertSame(request, filter(request));
    }

    private static void assertFilterQueries(HttpServletRequest request, String... expected) {
        assertArrayEquals(expected, request.getParameterValues("fq"));
        assertArrayEquals(expected, request.getParameterMap().get("fq"));
    }

    private static HttpServletRequest filter(HttpServletRequest request) throws Exception {
        FilterChain chain = mock(FilterChain.class);
        new ObjectTypeSolrParameterFilter().doFilter(request, mock(ServletResponse.class), chain);
        ArgumentCaptor<ServletRequest> captor = ArgumentCaptor.forClass(ServletRequest.class);
        verify(chain).doFilter(captor.capture(), any());
        return (HttpServletRequest) captor.getValue();
    }

    private static HttpServletRequest mockRequest(String pathInfo, Map<String, String[]> parameters) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getPathInfo()).thenReturn(pathInfo);
        when(request.getParameterMap()).thenReturn(parameters);
        parameters.forEach((name, values) -> {
            when(request.getParameter(name)).thenReturn(values[0]);
            when(request.getParameterValues(name)).thenReturn(values);
        });
        return request;
    }

}

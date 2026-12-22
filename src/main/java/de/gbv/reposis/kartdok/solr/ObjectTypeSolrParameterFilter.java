package de.gbv.reposis.kartdok.solr;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

public class ObjectTypeSolrParameterFilter implements Filter {

    static final String FILTER_QUERY_PARAMETER = "fq";

    static final String OBJECT_TYPE_QUERY = "objectType:mods";

    private static final String SELECT_PATH = "/select";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
        throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        chain.doFilter(isResultList(httpRequest) ? new ObjectTypeRequestWrapper(httpRequest) : request, response);
    }

    private static boolean isResultList(HttpServletRequest request) {
        return SELECT_PATH.equals(request.getPathInfo())
            && request.getParameter("wt") == null
            && request.getParameter("core") == null
            && !"xml".equals(request.getParameter("XSL.Style"));
    }

    private static final class ObjectTypeRequestWrapper extends HttpServletRequestWrapper {

        private ObjectTypeRequestWrapper(HttpServletRequest request) {
            super(request);
        }

        @Override
        public String[] getParameterValues(String name) {
            return FILTER_QUERY_PARAMETER.equals(name) ? getFilterQueries() : super.getParameterValues(name);
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            Map<String, String[]> parameters = new LinkedHashMap<>(super.getParameterMap());
            parameters.put(FILTER_QUERY_PARAMETER, getFilterQueries());
            return Collections.unmodifiableMap(parameters);
        }

        private String[] getFilterQueries() {
            String[] filterQueries = super.getParameterValues(FILTER_QUERY_PARAMETER);
            if (filterQueries == null) {
                return new String[] { OBJECT_TYPE_QUERY };
            }
            return Stream.concat(Arrays.stream(filterQueries), Stream.of(OBJECT_TYPE_QUERY))
                .distinct()
                .toArray(String[]::new);
        }

    }

}

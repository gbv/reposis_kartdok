package de.gbv.reposis.kartdok.solr;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import org.apache.solr.client.solrj.SolrQuery;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mycore.common.MCRSessionMgr;
import org.mycore.common.MCRSystemUserInformation;
import org.mycore.common.MCRTestCase;
import org.mycore.common.MCRUserInformation;
import org.mycore.solr.proxy.MCRSolrProxyServlet;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

public class OwnerSolrParameterFilterTest extends MCRTestCase {

    @Override
    protected Map<String, String> getTestProperties() {
        Map<String, String> testProperties = super.getTestProperties();
        testProperties.put("MIR.OwnerStrategy.AllowedRolesForSearch", "admin,editor");
        return testProperties;
    }

    @Test
    public void testGuest() throws Exception {
        MCRSessionMgr.getCurrentSession().setUserInformation(MCRSystemUserInformation.getGuestInstance());

        assertOwner("-*:*", filter(mockRequest(Map.of("owner", new String[] { "createdby:*" }))));
    }

    @Test
    public void testUser() throws Exception {
        setUser("anna", "submitter");

        assertOwner("createdby:anna", filter(mockRequest(Map.of("owner", new String[] { "createdby:*", "*:*" }))));
    }

    @Test
    public void testUserWithoutOwnerParameter() throws Exception {
        setUser("anna", "submitter");

        assertOwner("createdby:anna", filter(mockRequest(Map.of())));
    }

    @Test
    public void testUserIdIsEscaped() throws Exception {
        setUser("anna OR *:*");

        assertOwner("createdby:anna\\ OR\\ \\*\\:\\*", filter(mockRequest(Map.of())));
    }

    @Test
    public void testEditor() throws Exception {
        setUser("eddi", "editor");

        assertOwner("*:*", filter(mockRequest(Map.of("owner", new String[] { "createdby:eddi" }))));
    }

    @Test
    public void testUserIsResolvedOnAccess() throws Exception {
        MCRSessionMgr.getCurrentSession().setUserInformation(MCRSystemUserInformation.getGuestInstance());
        HttpServletRequest filtered = filter(mockRequest(Map.of()));

        setUser("anna");

        assertOwner("createdby:anna", filtered);
    }

    @Test
    public void testOtherParametersAreKept() throws Exception {
        setUser("anna");

        HttpServletRequest filtered = filter(mockRequest(Map.of("fq", new String[] { "a:1", "b:2" })));

        assertArrayEquals(new String[] { "a:1", "b:2" }, filtered.getParameterMap().get("fq"));
        assertArrayEquals(new String[] { "a:1", "b:2" }, filtered.getParameterValues("fq"));
        assertEquals("a:1", filtered.getParameter("fq"));
    }

    @Test
    public void testQueryAttribute() throws Exception {
        setUser("anna");
        SolrQuery query = new SolrQuery("*:*");
        query.add("owner", "createdby:*");
        HttpServletRequest request = mockRequest(Map.of());
        when(request.getAttribute(MCRSolrProxyServlet.QUERY_KEY)).thenReturn(query);

        filter(request);

        assertArrayEquals(new String[] { "createdby:anna" }, query.getParams("owner"));
        assertEquals("*:*", query.getQuery());
    }

    private static void assertOwner(String expected, HttpServletRequest request) {
        assertEquals(expected, request.getParameter("owner"));
        assertArrayEquals(new String[] { expected }, request.getParameterValues("owner"));
        assertArrayEquals(new String[] { expected }, request.getParameterMap().get("owner"));
        assertTrue(Collections.list(request.getParameterNames()).contains("owner"));
    }

    private static HttpServletRequest filter(HttpServletRequest request) throws Exception {
        FilterChain chain = mock(FilterChain.class);
        new OwnerSolrParameterFilter().doFilter(request, mock(ServletResponse.class), chain);
        ArgumentCaptor<ServletRequest> captor = ArgumentCaptor.forClass(ServletRequest.class);
        verify(chain).doFilter(captor.capture(), any());
        return (HttpServletRequest) captor.getValue();
    }

    private static HttpServletRequest mockRequest(Map<String, String[]> parameters) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameterMap()).thenReturn(parameters);
        parameters.forEach((name, values) -> {
            when(request.getParameter(name)).thenReturn(values[0]);
            when(request.getParameterValues(name)).thenReturn(values);
        });
        return request;
    }

    private static void setUser(String userId, String... roles) {
        Set<String> roleSet = Set.of(roles);
        MCRSessionMgr.getCurrentSession().setUserInformation(new MCRUserInformation() {
            @Override
            public String getUserID() {
                return userId;
            }

            @Override
            public boolean isUserInRole(String role) {
                return roleSet.contains(role);
            }

            @Override
            public String getUserAttribute(String attribute) {
                return null;
            }
        });
    }

}

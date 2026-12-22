package de.gbv.reposis.kartdok.solr;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.util.ClientUtils;
import org.mycore.common.MCRSessionMgr;
import org.mycore.common.MCRSystemUserInformation;
import org.mycore.common.MCRUserInformation;
import org.mycore.common.config.MCRConfiguration2;
import org.mycore.solr.proxy.MCRSolrProxyServlet;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

public class OwnerSolrParameterFilter implements Filter {

    static final String OWNER_PARAMETER = "owner";

    private static final String ALLOWED_ROLES_PROPERTY = "MIR.OwnerStrategy.AllowedRolesForSearch";

    private static final String ALL_OWNERS_QUERY = "*:*";

    private static final String NO_OWNER_QUERY = "-*:*";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
        throws IOException, ServletException {
        if (request.getAttribute(MCRSolrProxyServlet.QUERY_KEY) instanceof SolrQuery query) {
            query.set(OWNER_PARAMETER, getOwnerQuery());
        }
        chain.doFilter(new OwnerRequestWrapper((HttpServletRequest) request), response);
    }

    private static String getOwnerQuery() {
        if (!MCRSessionMgr.hasCurrentSession()) {
            return NO_OWNER_QUERY;
        }
        MCRUserInformation user = MCRSessionMgr.getCurrentSession().getUserInformation();
        if (MCRConfiguration2.getOrThrow(ALLOWED_ROLES_PROPERTY, MCRConfiguration2::splitValue)
            .anyMatch(user::isUserInRole)) {
            return ALL_OWNERS_QUERY;
        }
        if (MCRSystemUserInformation.getGuestInstance().getUserID().equals(user.getUserID())) {
            return NO_OWNER_QUERY;
        }
        return "createdby:" + ClientUtils.escapeQueryChars(user.getUserID());
    }

    private static final class OwnerRequestWrapper extends HttpServletRequestWrapper {

        private OwnerRequestWrapper(HttpServletRequest request) {
            super(request);
        }

        @Override
        public String getParameter(String name) {
            return OWNER_PARAMETER.equals(name) ? getOwnerQuery() : super.getParameter(name);
        }

        @Override
        public String[] getParameterValues(String name) {
            return OWNER_PARAMETER.equals(name) ? new String[] { getOwnerQuery() } : super.getParameterValues(name);
        }

        @Override
        public Enumeration<String> getParameterNames() {
            return Collections.enumeration(getParameterMap().keySet());
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            Map<String, String[]> parameters = new LinkedHashMap<>(super.getParameterMap());
            parameters.put(OWNER_PARAMETER, new String[] { getOwnerQuery() });
            return Collections.unmodifiableMap(parameters);
        }

    }

}

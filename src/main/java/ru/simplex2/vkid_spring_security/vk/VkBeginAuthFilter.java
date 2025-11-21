package ru.simplex2.vkid_spring_security.vk;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.codec.Hex;
import org.springframework.security.crypto.keygen.BytesKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Map;

public class VkBeginAuthFilter implements Filter {
    private static final Logger LOG = LoggerFactory.getLogger(VkBeginAuthFilter.class);
    private static final int STATE_KEY_LENGTH = 36;
    private static final SecureRandom random = new SecureRandom();
    private VkSettings vkSettings;

    public VkBeginAuthFilter(VkSettings vkSettings) {
        this.vkSettings = vkSettings;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException {
        HttpServletRequest httpServletRequest = (HttpServletRequest) request;
        LOG.debug("REQUEST URI: {}", httpServletRequest.getRequestURI());
        LOG.debug("PARAMETERS MAP: {}", request.getParameterMap().toString());
        LOG.debug("PARAMETER MAP PRETTY: {}", getParameterMapPrettyString(request));

        HttpServletResponse httpServletResponse = (HttpServletResponse) response;
        StringKeyGenerator keyGen = () -> {
            BytesKeyGenerator bytesKeyGen = new BytesKeyGenerator() {
                @Override
                public int getKeyLength() {
                    return STATE_KEY_LENGTH;
                }

                @Override
                public byte[] generateKey() {
                    byte[] bytes = new byte[STATE_KEY_LENGTH];
                    random.nextBytes(bytes);
                    return bytes;
                }
            };
            return new String(Hex.encode(bytesKeyGen.generateKey()));
        };

        String state = keyGen.generateKey();
        HttpSession httpSession = httpServletRequest.getSession();
        httpSession.setAttribute(VkEndAuthFilter.STATE_ATTRIBUTE_KEY, state);
        LOG.debug("VkBeginAuthFilter, Session id is {}", httpServletRequest.getSession().getId());
        LOG.debug("VkBeginAuthFilter, state is {}", state);
        httpServletResponse.sendRedirect("https://id.vk.ru/authorize?response_type=code&client_id=" + vkSettings.getClientId()
                + "&scope=email&redirect_uri=" + vkSettings.getRedirectUri()
                + "&code_challenge_method=S256&code_challenge=" + vkSettings.generateCodeChallenge(vkSettings.generateCodeVerifier())
                + "&state=" + state);
    }

    private StringBuilder getParameterMapPrettyString(ServletRequest request) {
        StringBuilder resultMapOutputString = new StringBuilder();
        for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
            String pair = entry.getKey() + " : " + String.join(", ", entry.getValue());
            resultMapOutputString.append(pair).append(System.lineSeparator());
        }
        return resultMapOutputString;
    }

    public VkSettings getVkSettings() {
        return vkSettings;
    }

    public void setVkSettings(VkSettings vkSettings) {
        this.vkSettings = vkSettings;
    }
}

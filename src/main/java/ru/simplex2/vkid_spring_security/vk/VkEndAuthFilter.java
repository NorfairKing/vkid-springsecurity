package ru.simplex2.vkid_spring_security.vk;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.AbstractAuthenticationProcessingFilter;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class VkEndAuthFilter extends AbstractAuthenticationProcessingFilter {
    private static final Logger LOG = LoggerFactory.getLogger(VkEndAuthFilter.class);

    private static final String DEFAULT_PROCESSING_URL = "/login/oauth2/code/vk";
    public static final String STATE_ATTRIBUTE_KEY = "ru.simplex2.vkid.state";
    private RestTemplate restTemplate = new RestTemplate();
    private AuthenticationManager authenticationManager;
    private VkSettings vkSettings;

    public VkEndAuthFilter(VkSettings vkSettings){
        this(DEFAULT_PROCESSING_URL, vkSettings);
    }

    public VkEndAuthFilter(String defaultFilterProcessesUrl, VkSettings vkSettings) {
        this(defaultFilterProcessesUrl, new ProviderManager(new VkAuthenticationProvider()), vkSettings);
    }

    public VkEndAuthFilter(AuthenticationManager authenticationManager, VkSettings vkSettings) {
        this(DEFAULT_PROCESSING_URL, authenticationManager, vkSettings);
    }

    public VkEndAuthFilter(String defaultFilterProcessesUrl, AuthenticationManager authenticationManager, VkSettings vkSettings) {
        super(defaultFilterProcessesUrl, authenticationManager);
        this.authenticationManager = authenticationManager;
        this.vkSettings = vkSettings;
    }

    public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response) throws AuthenticationException, IOException {
        Map<String, String[]> parameterMap = request.getParameterMap();
        LOG.debug("VkEndAuthFilter, Session id is {}", request.getSession().getId());
        LOG.debug("VkEndAUthFilter, state attribute is {}", request.getSession().getAttribute(STATE_ATTRIBUTE_KEY));
        String stateFromSession = request.getSession().getAttribute(STATE_ATTRIBUTE_KEY).toString();
        if (!stateFromSession.equals(parameterMap.get("state")[0])) {
            String errorMessage = "Wrong state!";
            response.sendError(400, errorMessage);
            throw new AuthenticationServiceException(errorMessage);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "authorization_code");
        body.add("code", parameterMap.get("code")[0]);
        body.add("code_verifier", vkSettings.getCodeVerifier());
        body.add("client_id", vkSettings.getClientId());
        body.add("device_id", parameterMap.get("device_id")[0]);
        body.add("redirect_uri", vkSettings.getRedirectUri());
        body.add("state", stateFromSession);

        HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<>(body, headers);
        ResponseEntity<Map> responseEntity = restTemplate.postForEntity("https://id.vk.ru/oauth2/auth", requestEntity, Map.class);
        Map<String, String> responseBodyMap = (Map<String, String>) responseEntity.getBody();



        MultiValueMap<String, String> userDataRequestBody = new LinkedMultiValueMap<>();
        userDataRequestBody.add("client_id", vkSettings.getClientId());
        userDataRequestBody.add("access_token", responseBodyMap.get("access_token"));
        HttpEntity<MultiValueMap<String, String>> userDataRequestEntity = new HttpEntity<>(userDataRequestBody, headers);
        ResponseEntity<Map> userDataResponseEntity = restTemplate.postForEntity("https://id.vk.ru/oauth2/user_info", userDataRequestEntity, Map.class);
        Map<String, Object> userData = (Map<String, Object>) userDataResponseEntity.getBody().get("user");

        VkUser vkUser = new VkUser();
        vkUser.setUserId(Long.valueOf(userData.get("user_id").toString()));
        vkUser.setSex(Integer.valueOf(userData.get("sex").toString()));
        vkUser.setFirstName(userData.get("first_name") == null ? null : userData.get("first_name").toString());
        vkUser.setLastName(userData.get("last_name") == null ? null : userData.get("last_name").toString());
        vkUser.setAvatar(userData.get("avatar") == null ? null : userData.get("avatar").toString());
        vkUser.setEmail(userData.get("email") == null ? null : userData.get("email").toString());
        vkUser.setPhone(userData.get("phone") == null ? null : userData.get("phone").toString());
        vkUser.setBirthday(userData.get("birthday") == null ? null : LocalDate.parse(userData.get("birthday").toString(), DateTimeFormatter.ofPattern("dd.MM.yyyy")));

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        VkOAuth2AuthenticationToken authRequest = new VkOAuth2AuthenticationToken(authorities, vkUser);
        return authenticationManager.authenticate(authRequest);
    }
}

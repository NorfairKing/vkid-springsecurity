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
import java.util.function.Consumer;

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
        Map responseData = userDataResponseEntity.getBody();
        Map<String, Object> userData = (Map<String, Object>) responseData.get("user");

        if (userData == null) {
            LOG.error("Key 'user' in response from 'https://id.vk.ru/oauth2/user_info' contains null value!");
            if (responseData.get("error") != null) {
                LOG.error("error : {}", responseData.get("error"));
            }
            if (responseData.get("error_description") != null) {
                LOG.error("error_description : {}", responseData.get("error_description"));
            }
            if (responseData.get("state") != null) {
                LOG.error("state : {}", responseData.get("state"));
            }
            return null;
        }
        VkUser vkUser = createVkUser(userData);

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        VkOAuth2AuthenticationToken authRequest = new VkOAuth2AuthenticationToken(authorities, vkUser);
        return authenticationManager.authenticate(authRequest);
    }

    private VkUser createVkUser(Map<String, Object> userData) {
        VkUser vkUser = new VkUser();

        if (userData.get("user_id") == null) {
            LOG.error("Required parameter 'user_id' from 'https://id.vk.ru/oauth2/user_info' response is null");
            vkUser.setUserId(null);
        } else {
            vkUser.setUserId(Long.parseLong(userData.get("user_id").toString()));
        }

        if (userData.get("sex") == null) {
            LOG.error("Required parameter 'sex' from 'https://id.vk.ru/oauth2/user_info' response is null");
            vkUser.setSex(null);
        } else {
            vkUser.setSex(Integer.parseInt(userData.get("sex").toString()));
        }

        setUserField("first_name", vkUser::setFirstName, userData);
        setUserField("last_name", vkUser::setLastName, userData);
        setUserField("avatar", vkUser::setAvatar, userData);
        setUserField("email", vkUser::setEmail, userData);
        setUserField("phone", vkUser::setPhone, userData);

        vkUser.setBirthday(userData.get("birthday") == null ? null : LocalDate.parse(userData.get("birthday").toString(), DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        return vkUser;
    }

    private void setUserField(String key, Consumer<String> consumer, Map<String, Object> userData){
        if (userData.get(key) == null) {
            LOG.error("Required key '{}' value from 'https://id.vk.ru/oauth2/user_info' response is null", key);
            consumer.accept(null);
        } else {
            consumer.accept(userData.get(key).toString());
        }
    }
}

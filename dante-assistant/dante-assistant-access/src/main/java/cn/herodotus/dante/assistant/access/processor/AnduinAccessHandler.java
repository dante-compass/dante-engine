/*
 * Copyright 2020-2030 码匠君<herodotus@aliyun.com>
 *
 * Dante Engine licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Dante Engine 是 Dante Cloud 系统核心组件库，采用 APACHE LICENSE 2.0 开源协议，您在使用过程中，需要注意以下几点：
 *
 * 1. 请不要删除和修改根目录下的LICENSE文件。
 * 2. 请不要删除和修改 Dante Engine 源码头部的版权声明。
 * 3. 请保留源码和相关描述文件的项目出处，作者声明等。
 * 4. 分发源码时候，请注明软件出处 <https://gitee.com/dromara/dante-cloud>
 * 5. 在修改包名，模块名称，项目代码等时，请注明软件出处 <https://gitee.com/dromara/dante-cloud>
 * 6. 若您的项目无法满足以上几点，可申请商业授权
 */

package cn.herodotus.dante.assistant.access.processor;

import cn.herodotus.dante.assistant.access.definition.AccessHandler;
import cn.herodotus.dante.assistant.access.definition.domain.AccessResponse;
import cn.herodotus.dante.assistant.access.definition.domain.AccessUserDetails;
import cn.herodotus.dante.assistant.access.exception.AccessIdentityVerificationFailedException;
import cn.herodotus.dante.security.domain.AccessPrincipal;
import org.apache.commons.lang3.ObjectUtils;
import org.dromara.anduin.definition.AuthRequest;
import org.dromara.anduin.domain.AuthCallback;
import org.dromara.anduin.domain.AuthResponse;
import org.dromara.anduin.domain.AuthToken;
import org.dromara.anduin.domain.AuthUserInfo;

/**
 * <p>Description: Anduin 接入处理器 </p>
 *
 * @author : gengwei.zheng
 * @date : 2022/1/25 17:45
 */
public class AnduinAccessHandler implements AccessHandler {

    private final AnduinRequestProcessor anduinRequestProcessor;

    public AnduinAccessHandler(AnduinRequestProcessor anduinRequestProcessor) {
        this.anduinRequestProcessor = anduinRequestProcessor;
    }

    @Override
    public AccessResponse preProcess(String core, String... params) {
        String url = anduinRequestProcessor.getAuthorizeUrl(core);

        AccessResponse accessResponse = new AccessResponse();
        accessResponse.setAuthorizeUrl(url);
        return accessResponse;
    }

    @Override
    public AccessUserDetails loadUserDetails(String source, AccessPrincipal accessPrincipal) {
        AuthRequest authRequest = anduinRequestProcessor.getAuthRequest(source);

        AuthCallback authCallback = AuthCallback.builder()
                .code(accessPrincipal.getCode())
                .state(accessPrincipal.getState())
                .alipayAuthCode(accessPrincipal.getAlipayAuthCode())
                .huaweiAuthorizationCode(accessPrincipal.getHuaweiAuthorizationCode())
                .twitterOAuthToken(accessPrincipal.getTwitterOAuthToken())
                .twitterOAuthVerifier(accessPrincipal.getTwitterOAuthVerifier())
                .build();

        AuthResponse<AuthUserInfo> response = authRequest.login(authCallback);
        if (response.ok()) {
            AuthUserInfo user = response.getData();
            return convertAuthUserToAccessUserDetails(user);
        }

        throw new AccessIdentityVerificationFailedException(response.getMessage());
    }

    private AccessUserDetails convertAuthUserToAccessUserDetails(AuthUserInfo source) {
        AccessUserDetails target = new AccessUserDetails();
        target.setUuid(source.getUuid());
        target.setUsername(source.getUsername());
        target.setNickname(source.getNickname());
        target.setAvatar(source.getAvatar());
        target.setBlog(source.getBlog());
        target.setCompany(source.getCompany());
        target.setLocation(source.getLocation());
        target.setEmail(source.getEmail());
        target.setRemark(source.getRemark());
        target.setGender(source.getGender());
        target.setSource(source.getSource());
        AuthToken authToken = source.getToken();
        if (ObjectUtils.isNotEmpty(authToken)) {
            setAccessUserInfo(target, authToken.getAccessToken(), authToken.getExpireIn(), authToken.getRefreshToken(), authToken.getRefreshTokenExpireIn(), authToken.getScope(), authToken.getTokenType(), authToken.getUid(), authToken.getOpenId(), authToken.getAccessCode(), authToken.getUnionId());
        }

        return target;
    }

    private void setAccessUserInfo(AccessUserDetails accessUserDetails, String accessToken, Integer expireIn, String refreshToken, Integer refreshTokenExpireIn, String scope, String tokenType, String uid, String openId, String accessCode, String unionId) {
        accessUserDetails.setAccessToken(accessToken);
        accessUserDetails.setExpireIn(expireIn);
        accessUserDetails.setRefreshToken(refreshToken);
        accessUserDetails.setRefreshTokenExpireIn(refreshTokenExpireIn);
        accessUserDetails.setScope(scope);
        accessUserDetails.setTokenType(tokenType);
        accessUserDetails.setUid(uid);
        accessUserDetails.setOpenId(openId);
        accessUserDetails.setAccessCode(accessCode);
        accessUserDetails.setUnionId(unionId);
    }
}

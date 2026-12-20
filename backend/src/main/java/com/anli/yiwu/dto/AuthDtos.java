package com.anli.yiwu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record RegisterReq(
            @NotBlank(message = "昵称不能为空") @Size(max = 20, message = "昵称最长 20 个字符") String username,
            @NotBlank(message = "手机号不能为空") @Size(min = 6, max = 20, message = "手机号格式不正确") String phone,
            @NotBlank(message = "密码不能为空") @Size(min = 6, max = 32, message = "密码长度需在 6-32 位之间") String password,
            String campus,
            String college,
            String studentNo,
            String realName,
            String email
    ) {
    }

    public record LoginReq(
            @NotBlank(message = "账号不能为空") String account,
            @NotBlank(message = "密码不能为空") String password
    ) {
    }

    public record LoginResp(String token, UserVO user) {
    }

    public record UpdateProfileReq(
            @Size(max = 20, message = "昵称最长 20 个字符") String username,
            String email,
            String avatar,
            String campus,
            String college,
            String studentNo,
            String realName
    ) {
    }

    public record UserVO(
            Long id, String username, String phone, String email, String avatar,
            String campus, String college, String studentNo, String realName,
            boolean verified, String role, Integer creditScore, Integer status, String createdAt
    ) {
    }
}

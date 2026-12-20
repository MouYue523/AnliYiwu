package com.anli.yiwu.service;

import com.anli.yiwu.common.BizException;
import com.anli.yiwu.dto.AuthDtos;
import com.anli.yiwu.entity.User;
import com.anli.yiwu.mapper.UserMapper;
import com.anli.yiwu.security.JwtAuthFilter;
import com.anli.yiwu.security.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class AuthService {

    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    public AuthDtos.LoginResp register(AuthDtos.RegisterReq req) {
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getPhone, req.phone().trim())) > 0) {
            throw new BizException("该手机号已注册");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, req.username().trim())) > 0) {
            throw new BizException("该昵称已被使用");
        }
        String studentNo = trimToNull(req.studentNo());
        if (studentNo != null && userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getStudentNo, studentNo)) > 0) {
            throw new BizException("该学号已被其他账号认证");
        }
        User user = new User();
        user.setUsername(req.username().trim());
        user.setPhone(req.phone().trim());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setCampus(trimToNull(req.campus()));
        user.setCollege(trimToNull(req.college()));
        user.setStudentNo(studentNo);
        user.setRealName(trimToNull(req.realName()));
        user.setEmail(trimToNull(req.email()));
        user.setVerified(isVerifiable(user) ? 1 : 0);
        user.setRole("USER");
        user.setCreditScore(100);
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        return new AuthDtos.LoginResp(jwtUtil.generate(user.getId(), user.getRole()), toVO(user));
    }

    public AuthDtos.LoginResp login(AuthDtos.LoginReq req) {
        String account = req.account().trim();
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .and(w -> w.eq(User::getPhone, account).or().eq(User::getUsername, account))
                .last("limit 1"));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new BizException("账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "账号已被禁用，请联系管理员");
        }
        return new AuthDtos.LoginResp(jwtUtil.generate(user.getId(), user.getRole()), toVO(user));
    }

    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        long ttl = jwtUtil.remainingSeconds(token);
        if (ttl > 0) {
            redisTemplate.opsForValue().set(JwtAuthFilter.BLACKLIST_PREFIX + token, "1", Duration.ofSeconds(ttl));
        }
    }

    public AuthDtos.UserVO getMe(Long uid) {
        User user = requireUser(uid);
        return toVO(user);
    }

    public AuthDtos.UserVO updateProfile(Long uid, AuthDtos.UpdateProfileReq req) {
        User user = requireUser(uid);
        if (req.username() != null && !req.username().isBlank() && !req.username().trim().equals(user.getUsername())) {
            long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, req.username().trim()).ne(User::getId, uid));
            if (count > 0) {
                throw new BizException("该昵称已被使用");
            }
            user.setUsername(req.username().trim());
        }
        if (req.studentNo() != null) {
            String sno = trimToNull(req.studentNo());
            if (sno != null && !sno.equals(user.getStudentNo())) {
                long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                        .eq(User::getStudentNo, sno).ne(User::getId, uid));
                if (count > 0) {
                    throw new BizException("该学号已被其他账号认证");
                }
            }
            user.setStudentNo(sno);
        }
        if (req.realName() != null) {
            user.setRealName(trimToNull(req.realName()));
        }
        if (req.college() != null) {
            user.setCollege(trimToNull(req.college()));
        }
        if (req.campus() != null) {
            user.setCampus(trimToNull(req.campus()));
        }
        if (req.email() != null) {
            user.setEmail(trimToNull(req.email()));
        }
        if (req.avatar() != null) {
            user.setAvatar(trimToNull(req.avatar()));
        }
        // 真实姓名 + 学号 + 学院 三项齐全即视为完成学号认证
        user.setVerified(isVerifiable(user) ? 1 : 0);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return toVO(user);
    }

    public User requireUser(Long uid) {
        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        return user;
    }

    public AuthDtos.UserVO toVO(User u) {
        return new AuthDtos.UserVO(
                u.getId(), u.getUsername(), u.getPhone(), u.getEmail(), u.getAvatar(),
                u.getCampus(), u.getCollege(), u.getStudentNo(), u.getRealName(),
                u.getVerified() != null && u.getVerified() == 1, u.getRole(),
                u.getCreditScore(), u.getStatus(),
                u.getCreatedAt() == null ? null : u.getCreatedAt().format(DATE_FMT));
    }

    private boolean isVerifiable(User u) {
        return notBlank(u.getRealName()) && notBlank(u.getStudentNo()) && notBlank(u.getCollege());
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}

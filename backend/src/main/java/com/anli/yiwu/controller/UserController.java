package com.anli.yiwu.controller;

import com.anli.yiwu.common.Result;
import com.anli.yiwu.dto.AuthDtos;
import com.anli.yiwu.dto.GoodsDtos;
import com.anli.yiwu.dto.WantedDtos;
import com.anli.yiwu.security.SecurityUtil;
import com.anli.yiwu.service.AuthService;
import com.anli.yiwu.service.GoodsService;
import com.anli.yiwu.service.WantedService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "用户中心")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;
    private final GoodsService goodsService;
    private final WantedService wantedService;

    @Operation(summary = "当前登录用户信息")
    @GetMapping("/me")
    public Result<AuthDtos.UserVO> me() {
        return Result.ok(authService.getMe(SecurityUtil.currentUserId()));
    }

    @Operation(summary = "修改资料；真实姓名 + 学号 + 学院齐全后自动完成学号认证")
    @PutMapping("/me")
    public Result<AuthDtos.UserVO> updateMe(@Valid @RequestBody AuthDtos.UpdateProfileReq req) {
        return Result.ok(authService.updateProfile(SecurityUtil.currentUserId(), req));
    }

    @Operation(summary = "我发布的闲置")
    @GetMapping("/me/goods")
    public Result<List<GoodsDtos.GoodsVO>> myGoods() {
        return Result.ok(goodsService.myGoods(SecurityUtil.currentUserId()));
    }

    @Operation(summary = "我的收藏")
    @GetMapping("/me/favorites")
    public Result<List<GoodsDtos.GoodsVO>> myFavorites() {
        return Result.ok(goodsService.myFavorites(SecurityUtil.currentUserId()));
    }

    @Operation(summary = "我的求购")
    @GetMapping("/me/wanted")
    public Result<List<WantedDtos.WantedVO>> myWanted() {
        return Result.ok(wantedService.myWanted(SecurityUtil.currentUserId()));
    }
}

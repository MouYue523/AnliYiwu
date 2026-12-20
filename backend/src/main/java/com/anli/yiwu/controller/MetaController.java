package com.anli.yiwu.controller;

import com.anli.yiwu.common.Result;
import com.anli.yiwu.entity.Carousel;
import com.anli.yiwu.entity.Category;
import com.anli.yiwu.mapper.CarouselMapper;
import com.anli.yiwu.mapper.CategoryMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "基础数据")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MetaController {

    private final CategoryMapper categoryMapper;
    private final CarouselMapper carouselMapper;

    @Operation(summary = "商品分类")
    @GetMapping("/categories")
    public Result<List<Category>> categories() {
        return Result.ok(categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, 1).orderByAsc(Category::getSort)));
    }

    @Operation(summary = "首页轮播图")
    @GetMapping("/carousel")
    public Result<List<Carousel>> carousel() {
        return Result.ok(carouselMapper.selectList(new LambdaQueryWrapper<Carousel>()
                .eq(Carousel::getStatus, 1).orderByAsc(Carousel::getSort)));
    }
}

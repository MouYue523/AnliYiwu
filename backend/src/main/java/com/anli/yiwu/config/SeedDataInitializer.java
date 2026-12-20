package com.anli.yiwu.config;

import com.anli.yiwu.entity.Goods;
import com.anli.yiwu.entity.User;
import com.anli.yiwu.entity.Wanted;
import com.anli.yiwu.mapper.GoodsMapper;
import com.anli.yiwu.mapper.UserMapper;
import com.anli.yiwu.mapper.WantedMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 首次启动（app_user 为空）时插入演示数据：管理员、3 个学生账号、8 件闲置、2 条求购。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeedDataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final GoodsMapper goodsMapper;
    private final WantedMapper wantedMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userMapper.selectCount(null) > 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();

        User admin = createUser("admin", "13900000000", "admin123", "山南校区", null, null, "平台管理员", "ADMIN", 1, now.minusDays(30));
        User an = createUser("小安", "13800138001", "123456", "山南校区", "计算机科学与工程学院", "2026301001", "王安", "USER", 1, now.minusDays(20));
        User li = createUser("小理", "13800138002", "123456", "洞山校区", "机械工程学院", "2026302002", "李理", "USER", 1, now.minusDays(18));
        User ali = createUser("阿理", "13800138003", "123456", "山南校区", "经济与管理学院", "2026303003", "张理", "USER", 1, now.minusDays(15));

        seedGoods(an, li, ali, now);
        seedWanted(li, ali, now);
        log.info("演示数据已初始化：管理员 admin/admin123，学生账号 13800138001/123456");
    }

    private User createUser(String username, String phone, String rawPassword, String campus,
                            String college, String studentNo, String realName, String role, int verified, LocalDateTime createdAt) {
        User u = new User();
        u.setUsername(username);
        u.setPhone(phone);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setCampus(campus);
        u.setCollege(college);
        u.setStudentNo(studentNo);
        u.setRealName(realName);
        u.setVerified(verified);
        u.setRole(role);
        u.setCreditScore(100);
        u.setStatus(1);
        u.setCreatedAt(createdAt);
        u.setUpdatedAt(createdAt);
        userMapper.insert(u);
        return u;
    }

    private void seedGoods(User an, User li, User ali, LocalDateTime now) {
        goods(an, "《高等数学》同济第七版 上下册 + 习题全解", "大一用过的同济七版高数教材，上册几乎全新只画了几条重点，下册带习题全解。山南校区图书馆或宿舍楼下自提。",
                "25.00", "89.00", 1L, "山南校区", "九成新", "/seed/goods-1.svg", 86, 12, now.minusDays(5));
        goods(li, "捷安特山地车 24 速 带锁", "毕业学长出，捷安特 ATX 系列 24 速山地车，刹车和变速都刚保养过，送车锁和打气筒。洞山校区可看车。",
                "320.00", "1299.00", 3L, "洞山校区", "八成新", "/seed/goods-2.svg", 132, 21, now.minusDays(4));
        goods(an, "罗技 M590 静音无线鼠标", "静音版 M590，支持双设备切换，买来用了两个月，功能一切正常，含接收器和包装盒。",
                "45.00", "169.00", 2L, "山南校区", "九成新", "/seed/goods-3.svg", 54, 6, now.minusDays(3));
        goods(li, "迷你小冰箱 25L 宿舍可用", "25L 宿舍小冰箱，冷藏效果很好，声音很小，毕业带不走低价出。仅限洞山校区自提。",
                "150.00", "399.00", 4L, "洞山校区", "七成新", "/seed/goods-4.svg", 70, 9, now.minusDays(3));
        goods(ali, "尤尼克斯羽毛球拍 单拍", "尤尼克斯入门拍，24 磅已穿线，拍框无磕碰，送两个手胶和一个球。",
                "80.00", "260.00", 5L, "山南校区", "九成新", "/seed/goods-5.svg", 41, 4, now.minusDays(2));
        goods(ali, "考研英语一 黄皮书真题 2010-2025", "考研上岸出，英语一黄皮书真题全套，有少量笔记，不影响使用。",
                "35.00", "128.00", 1L, "洞山校区", "八成新", "/seed/goods-6.svg", 63, 8, now.minusDays(2));
        goods(an, "iPad 9 64G WiFi 版 银色", "iPad 9 代 64G WiFi 版，成色很好，一直贴膜带壳，电池健康，配原装充电器。",
                "1150.00", "2499.00", 2L, "山南校区", "九成新", "/seed/goods-7.svg", 158, 27, now.minusDays(1));
        goods(li, "宿舍折叠小桌板", "可折叠床上小桌板，带杯架和散热孔，买来没用几次。",
                "15.00", "59.00", 4L, "山南校区", "九成新", "/seed/goods-8.svg", 29, 2, now.minusDays(1));
    }

    private void goods(User seller, String title, String desc, String price, String originalPrice,
                       Long categoryId, String campus, String condition, String cover,
                       int viewCount, int favoriteCount, LocalDateTime createdAt) {
        Goods g = new Goods();
        g.setTitle(title);
        g.setDescription(desc);
        g.setPrice(new BigDecimal(price));
        g.setOriginalPrice(new BigDecimal(originalPrice));
        g.setCategoryId(categoryId);
        g.setCampus(campus);
        g.setConditionLevel(condition);
        g.setStock(1);
        g.setCoverUrl(cover);
        g.setImages("[\"" + cover + "\"]");
        g.setSellerId(seller.getId());
        g.setViewCount(viewCount);
        g.setFavoriteCount(favoriteCount);
        g.setStatus("ON_SALE");
        g.setCreatedAt(createdAt);
        g.setUpdatedAt(createdAt);
        goodsMapper.insert(g);
    }

    private void seedWanted(User li, User ali, LocalDateTime now) {
        wanted(li, "求购 二手《电路》邱关源 第五版", "最好带课后习题答案，山南校区可自提，价格好商量。",
                "10.00", "30.00", 1L, "山南校区", now.minusDays(2));
        wanted(ali, "求购 山南校区二手电动车 带牌", "续航 30km 以上，有牌照和充电器，预算可小刀。",
                "400.00", "900.00", 3L, "山南校区", now.minusDays(1));
    }

    private void wanted(User user, String title, String desc, String min, String max,
                        Long categoryId, String campus, LocalDateTime createdAt) {
        Wanted w = new Wanted();
        w.setUserId(user.getId());
        w.setTitle(title);
        w.setDescription(desc);
        w.setBudgetMin(new BigDecimal(min));
        w.setBudgetMax(new BigDecimal(max));
        w.setCategoryId(categoryId);
        w.setCampus(campus);
        w.setStatus("OPEN");
        w.setReplyCount(0);
        w.setCreatedAt(createdAt);
        w.setUpdatedAt(createdAt);
        wantedMapper.insert(w);
    }
}

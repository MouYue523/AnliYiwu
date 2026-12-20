package com.anli.yiwu.service;

import com.anli.yiwu.common.BizException;
import com.anli.yiwu.common.PageResult;
import com.anli.yiwu.dto.WantedDtos;
import com.anli.yiwu.entity.Category;
import com.anli.yiwu.entity.User;
import com.anli.yiwu.entity.Wanted;
import com.anli.yiwu.entity.WantedReply;
import com.anli.yiwu.mapper.CategoryMapper;
import com.anli.yiwu.mapper.UserMapper;
import com.anli.yiwu.mapper.WantedMapper;
import com.anli.yiwu.mapper.WantedReplyMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WantedService {

    private final WantedMapper wantedMapper;
    private final WantedReplyMapper replyMapper;
    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;

    public PageResult<WantedDtos.WantedVO> page(int page, int size, String campus, String keyword) {
        LambdaQueryWrapper<Wanted> qw = new LambdaQueryWrapper<Wanted>().eq(Wanted::getStatus, "OPEN");
        if (campus != null && !campus.isBlank()) {
            qw.eq(Wanted::getCampus, campus);
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Wanted::getTitle, keyword.trim()).or().like(Wanted::getDescription, keyword.trim()));
        }
        qw.orderByDesc(Wanted::getCreatedAt);
        Page<Wanted> p = wantedMapper.selectPage(new Page<>(Math.max(1, page), Math.min(50, Math.max(1, size))), qw);
        List<WantedDtos.WantedVO> list = p.getRecords().stream()
                .map(w -> toVO(w, null)).collect(Collectors.toList());
        return new PageResult<>(list, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public WantedDtos.WantedVO detail(Long id) {
        Wanted w = wantedMapper.selectById(id);
        if (w == null) {
            throw new BizException(404, "求购信息不存在");
        }
        List<WantedReply> replies = replyMapper.selectList(new LambdaQueryWrapper<WantedReply>()
                .eq(WantedReply::getWantedId, id).orderByDesc(WantedReply::getCreatedAt));
        List<WantedDtos.ReplyVO> replyVOs = replies.stream().map(this::toReplyVO).collect(Collectors.toList());
        return toVO(w, replyVOs);
    }

    public Long create(Long uid, WantedDtos.WantedReq req) {
        if (req.budgetMin() != null && req.budgetMax() != null
                && req.budgetMin().compareTo(req.budgetMax()) > 0) {
            throw new BizException("预算下限不能大于上限");
        }
        Wanted w = new Wanted();
        w.setUserId(uid);
        w.setTitle(req.title().trim());
        w.setDescription(req.description() == null ? null : req.description().trim());
        w.setBudgetMin(req.budgetMin());
        w.setBudgetMax(req.budgetMax());
        w.setCategoryId(req.categoryId());
        w.setCampus(req.campus().trim());
        w.setStatus("OPEN");
        w.setReplyCount(0);
        w.setCreatedAt(LocalDateTime.now());
        w.setUpdatedAt(LocalDateTime.now());
        wantedMapper.insert(w);
        return w.getId();
    }

    @Transactional
    public WantedDtos.ReplyVO reply(Long uid, Long wantedId, WantedDtos.ReplyReq req) {
        Wanted w = wantedMapper.selectById(wantedId);
        if (w == null) {
            throw new BizException(404, "求购信息不存在");
        }
        if (!"OPEN".equals(w.getStatus())) {
            throw new BizException("该求购已结束");
        }
        if (w.getUserId().equals(uid)) {
            throw new BizException("不能应征自己发布的求购");
        }
        WantedReply reply = new WantedReply();
        reply.setWantedId(wantedId);
        reply.setUserId(uid);
        reply.setContent(req.content().trim());
        reply.setOfferedPrice(req.offeredPrice());
        reply.setStatus("ACTIVE");
        reply.setCreatedAt(LocalDateTime.now());
        replyMapper.insert(reply);
        wantedMapper.update(null, new UpdateWrapper<Wanted>().eq("id", wantedId)
                .setSql("reply_count = reply_count + 1"));
        return toReplyVO(reply);
    }

    @Transactional
    public void accept(Long uid, Long replyId) {
        WantedReply reply = replyMapper.selectById(replyId);
        if (reply == null) {
            throw new BizException(404, "应征记录不存在");
        }
        Wanted w = wantedMapper.selectById(reply.getWantedId());
        if (w == null) {
            throw new BizException(404, "求购信息不存在");
        }
        if (!w.getUserId().equals(uid)) {
            throw new BizException(403, "只能由求购发布者接受应征");
        }
        if (!"OPEN".equals(w.getStatus())) {
            throw new BizException("该求购已结束");
        }
        reply.setStatus("ACCEPTED");
        replyMapper.updateById(reply);
        replyMapper.update(null, new UpdateWrapper<WantedReply>()
                .eq("wanted_id", w.getId()).ne("id", replyId).set("status", "REJECTED"));
        w.setStatus("CLOSED");
        w.setUpdatedAt(LocalDateTime.now());
        wantedMapper.updateById(w);
    }

    public void close(Long uid, Long wantedId) {
        Wanted w = wantedMapper.selectById(wantedId);
        if (w == null) {
            throw new BizException(404, "求购信息不存在");
        }
        if (!w.getUserId().equals(uid)) {
            throw new BizException(403, "只能关闭自己发布的求购");
        }
        w.setStatus("CLOSED");
        w.setUpdatedAt(LocalDateTime.now());
        wantedMapper.updateById(w);
    }

    public List<WantedDtos.WantedVO> myWanted(Long uid) {
        return wantedMapper.selectList(new LambdaQueryWrapper<Wanted>()
                        .eq(Wanted::getUserId, uid).orderByDesc(Wanted::getCreatedAt))
                .stream().map(w -> toVO(w, null)).collect(Collectors.toList());
    }

    private WantedDtos.WantedVO toVO(Wanted w, List<WantedDtos.ReplyVO> replies) {
        User user = userMapper.selectById(w.getUserId());
        Category category = w.getCategoryId() == null ? null : categoryMapper.selectById(w.getCategoryId());
        return new WantedDtos.WantedVO(
                w.getId(), w.getUserId(),
                user != null ? user.getUsername() : "已注销用户",
                user != null ? user.getAvatar() : null,
                user != null ? user.getCampus() : null,
                user != null && user.getVerified() != null && user.getVerified() == 1,
                w.getTitle(), w.getDescription(), w.getBudgetMin(), w.getBudgetMax(),
                w.getCategoryId(), category != null ? category.getName() : null,
                w.getCampus(), w.getStatus(), w.getReplyCount(),
                w.getCreatedAt() == null ? null : w.getCreatedAt().format(AuthService.DATE_FMT), replies);
    }

    private WantedDtos.ReplyVO toReplyVO(WantedReply r) {
        User user = userMapper.selectById(r.getUserId());
        return new WantedDtos.ReplyVO(
                r.getId(), r.getWantedId(), r.getUserId(),
                user != null ? user.getUsername() : "已注销用户",
                user != null ? user.getAvatar() : null,
                user != null && user.getVerified() != null && user.getVerified() == 1,
                r.getContent(), r.getOfferedPrice(), r.getStatus(),
                r.getCreatedAt() == null ? null : r.getCreatedAt().format(AuthService.DATE_FMT));
    }
}

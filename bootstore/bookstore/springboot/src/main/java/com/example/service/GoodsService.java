package com.example.service;

import cn.hutool.core.date.DateUtil;
import com.example.entity.Account;
import com.example.entity.Collect;
import com.example.entity.Goods;
import com.example.exception.CustomException;
import com.example.mapper.CollectMapper;
import com.example.mapper.GoodsMapper;
import com.example.utils.TokenUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 业务层方法
 */
@Service
public class GoodsService {
    private static final Pattern GOODS_NUMBER_KEY =
            Pattern.compile("\\bfor key ['`](?:goods\\.)?no['`]", Pattern.CASE_INSENSITIVE);

    @Resource
    private GoodsMapper goodsMapper;
    @Resource
    private CollectMapper collectMapper;

    private void validate(Goods g){
        com.example.utils.Checks.text(g.getName(),100,"图书名称");
        com.example.utils.Checks.require(g.getCategoryId()!=null,"请选择分类");
        com.example.utils.Checks.require(g.getPrice()!=null&&g.getPrice().signum()>=0&&g.getPrice().scale()<=2&&g.getPrice().compareTo(new java.math.BigDecimal("99999999"))<=0,"价格须为有效的非负金额，最多两位小数");
        com.example.utils.Checks.require(g.getStore()!=null&&g.getStore()>=0,"库存须为非负整数");
        com.example.utils.Checks.require(g.getDiscount()!=null&&g.getDiscount().signum()>=0&&g.getDiscount().compareTo(java.math.BigDecimal.ONE)<=0,"折扣须在0至1之间");
        com.example.utils.Checks.require(java.util.Set.of("上架","下架").contains(g.getStatus()==null?"":g.getStatus()),"请选择上架状态");
    }
    public void add(Goods goods) {
        validate(goods);
        goods.setSaleCount(0);
        goods.setViewCount(0);
        goods.setDate(DateUtil.today());
        try {
            goodsMapper.insert(goods);
        } catch (DuplicateKeyException e) {
            throw explainDuplicateNumber(goods, e);
        }
    }

    public void updateById(Goods goods) {
        validate(goods);
        try {
            goodsMapper.updateById(goods);
        } catch (DuplicateKeyException e) {
            throw explainDuplicateNumber(goods, e);
        }
    }

    private RuntimeException explainDuplicateNumber(Goods goods, DuplicateKeyException exception) {
        String detail = exception.getMostSpecificCause().getMessage();
        if (detail != null && GOODS_NUMBER_KEY.matcher(detail).find()) {
            return new CustomException("409", "图书编号“" + goods.getNo() + "”已被使用，请填写其他编号");
        }
        return exception;
    }

    public void deleteById(Integer id) {
        goodsMapper.deleteById(id);
    }

    public void deleteBatch(List<Integer> ids) {
        for (Integer id : ids) {
            goodsMapper.deleteById(id);
        }
    }

    public Goods selectById(Integer id) {
        Goods goods = goodsMapper.selectById(id);
        Account currentUser = TokenUtils.getCurrentUser();
        if (currentUser != null && goods != null) {
            Collect collect = collectMapper.selectByUserIdAndGoodsId(currentUser.getId(), id);
            goods.setUserCollect(collect != null);
        }
        return goods;
    }

    public List<Goods> selectAll(Goods goods) {
        return goodsMapper.selectAll(goods);
    }

    public PageInfo<Goods> selectPage(Goods goods, Integer pageNum, Integer pageSize) {
        com.example.utils.Checks.require(pageNum!=null&&pageNum>0&&pageSize!=null&&pageSize>0&&pageSize<=100,"分页参数无效");
        PageHelper.startPage(pageNum, pageSize);
        List<Goods> list = goodsMapper.selectAll(goods);
        return PageInfo.of(list);
    }

}

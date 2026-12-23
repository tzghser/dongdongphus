package com.example.controller;

import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.example.common.Result;
import com.example.common.enums.RoleEnum;
import com.example.entity.*;
import com.example.mapper.OrderDetailMapper;
import com.example.service.*;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RestController
public class WebController {

    @Resource
    private CaptchaService captchaService;

    @Resource
    private AdminService adminService;

    @Resource
    private UserService userService;

    @Resource
    OrdersService ordersService;
    @Resource
    OrderDetailMapper orderDetailMapper;
    @Resource
    CategoryService categoryService;
    @Resource
    GoodsService goodsService;

    /**
     * 默认请求接口
     */
    @GetMapping("/api/hello")
    public Result hello () {
        return Result.success();
    }

    /**
     * 登录
     */
    @PostMapping("/login")
    public Result login(@RequestBody Account account) {
        captchaService.verify(account.getCaptchaId(), account.getCaptchaCode(), "login");
        Account loginAccount = null;
        if (RoleEnum.ADMIN.name().equals(account.getRole())) {
            loginAccount = adminService.login(account);
        } else if (RoleEnum.USER.name().equals(account.getRole())) {
            loginAccount = userService.login(account);
        }
        com.example.utils.Checks.require(loginAccount!=null,"请选择有效角色");
        return Result.success(loginAccount);
    }

    /**
     * 注册
     */
    @PostMapping("/register")
    public Result register(@RequestBody User user) {
        captchaService.verify(user.getCaptchaId(), user.getCaptchaCode(), "register");
        userService.add(user);
        return Result.success();
    }

    /**
     * 修改密码
     */
    @PutMapping("/updatePassword")
    public Result updatePassword(@RequestBody Account account) {
        account.setRole(com.example.utils.Checks.current().getRole());
        if (RoleEnum.ADMIN.name().equals(account.getRole())) {
            adminService.updatePassword(account);
        } else if (RoleEnum.USER.name().equals(account.getRole())) {
            userService.updatePassword(account);
        }
        return Result.success();
    }

    @GetMapping("/selectLine")
    public Result selectLine() {
        // 返回横轴的日期的数据
        Date todayDate = new Date();
        DateTime startDate = DateUtil.offsetDay(todayDate, -30);
        List<DateTime> dateTimeList = DateUtil.rangeToList(startDate, todayDate, DateField.DAY_OF_YEAR);
        List<String> dateStrList = dateTimeList.stream().map(DateUtil::formatDate).toList();
        List<BigDecimal> countList = new ArrayList<>();
        for (String dateStr : dateStrList) {
            List<Orders> ordersList = ordersService.selectByDate(dateStr);
            BigDecimal total = ordersList.stream().map(Orders::getTotal).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            countList.add(total);
        }
        Map<String, Object> map = Map.of(
                "date", dateStrList,
                "count", countList
        );
        return Result.success(map);
    }

    @GetMapping("/selectPie")
    public Result selectPie() {
        List<Map<String, Object>> list = new ArrayList<>();
        List<Orders> ordersList = ordersService.selectAll(null);
        ordersList = ordersList.stream().filter(orders -> orders.getStatus().equals("已完成")).toList();

        Set<String> goodsNameSet = new HashSet<>();
        List<OrderDetail> orderDetailList = new ArrayList<>();  // 已完成的订单的对应的商品信息
        for (Orders orders : ordersList) {
            orderDetailList.addAll(orderDetailMapper.selectByOrderId(orders.getId()));
            goodsNameSet.addAll(orderDetailList.stream().map(OrderDetail::getGoodsName).collect(Collectors.toSet()));
        }
        for (String name : goodsNameSet) {
            List<OrderDetail> detailList = orderDetailList.stream().filter(orderDetail -> orderDetail.getGoodsName().equals(name)).toList();
            BigDecimal total = BigDecimal.ZERO;
            for (OrderDetail orderDetail : detailList) {
                total = total.add(orderDetail.getPrice().multiply(BigDecimal.valueOf(orderDetail.getNum())));
            }
            Map<String, Object> map = Map.of(
                    "name", name,
                    "value", total
            );
            list.add(map);
        }
        return Result.success(list);
    }

    @GetMapping("/selectTop5")
    public Result selectTop5() {
        // 只取已完成订单
        List<Orders> ordersList = ordersService.selectAll(null)
                .stream()
                .filter(orders -> "已完成".equals(orders.getStatus()))
                .toList();

        // 收集所有订单详情
        List<OrderDetail> orderDetailList = new ArrayList<>();
        for (Orders orders : ordersList) {
            orderDetailList.addAll(orderDetailMapper.selectByOrderId(orders.getId()));
        }

        // 按商品名分组，统计销售额
        Map<String, BigDecimal> totalMap = orderDetailList.stream()
                .collect(Collectors.groupingBy(
                        OrderDetail::getGoodsName,
                        Collectors.mapping(
                                d -> d.getPrice().multiply(BigDecimal.valueOf(d.getNum())),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // 排序取前五
        List<Map<String, Object>> list = totalMap.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue())) // 按销售额降序
                .limit(5)
                .map(e -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("name", e.getKey());
                    map.put("value", e.getValue());
                    return map;
                })
                .collect(Collectors.toList());  // JDK 8 兼容写法

        return Result.success(list);

    }


    // 分类下的商品数量比例
    @GetMapping("/selectPie1")
    public Result selectPie1() {
        List<Map<String, Object>> list = new ArrayList<>();
        List<Goods> goodsList = goodsService.selectAll(null);
        List<Category> categoryList = categoryService.selectAll(null);
        for (Category category : categoryList) {
            long count = goodsList.stream().filter(goods -> goods.getCategoryId().equals(category.getId())).count();
            Map<String, Object> map = Map.of(
                    "name", category.getName(),
                    "value", count
            );
            list.add(map);
        }
        return Result.success(list);
    }

}

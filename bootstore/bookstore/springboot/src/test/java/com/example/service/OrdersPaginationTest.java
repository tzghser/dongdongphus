package com.example.service;

import com.example.entity.*;
import com.example.exception.CustomException;
import com.example.mapper.*;
import com.example.utils.TokenUtils;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.junit.jupiter.api.*;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrdersPaginationTest {
    private OrdersService service;
    private OrdersMapper orders;
    private OrderDetailMapper details;
    private Account current;
    private MockedStatic<TokenUtils> tokens;

    @BeforeEach
    void setup() {
        PageHelper.clearPage();
        service = new OrdersService();
        orders = mock(OrdersMapper.class);
        details = mock(OrderDetailMapper.class);
        ReflectionTestUtils.setField(service, "ordersMapper", orders);
        ReflectionTestUtils.setField(service, "orderDetailMapper", details);
        current = new Account(); current.setId(7); current.setRole("ADMIN");
        tokens = mockStatic(TokenUtils.class);
        tokens.when(TokenUtils::getCurrentUser).thenAnswer(call -> {
            // TokenUtils loads the current account through MyBatis in production.
            // It must never consume the order query's pagination settings.
            assertNull(PageHelper.getLocalPage(), "Resolve account before starting order pagination");
            return current;
        });
    }

    @AfterEach
    void close() {
        tokens.close();
        PageHelper.clearPage();
    }

    @Test
    void adminSecondPageRetainsOrderTotalAndUnpagedDetails() {
        when(orders.selectAll(any())).thenAnswer(call -> {
            Page<Orders> context = PageHelper.getLocalPage();
            assertNotNull(context);
            assertEquals(2, context.getPageNum());
            assertEquals(10, context.getPageSize());
            Page<Orders> result = new Page<>(2, 10);
            result.setTotal(25);
            for (int id = 11; id <= 20; id++) {
                Orders order = new Orders(); order.setId(id); result.add(order);
            }
            // Simulate the MyBatis PageInterceptor clearing its thread context.
            PageHelper.clearPage();
            return result;
        });
        when(details.selectByOrderId(any())).thenAnswer(call -> {
            assertNull(PageHelper.getLocalPage());
            return List.of(new OrderDetail());
        });
        var result = service.selectPage(new Orders(), 2, 10);
        assertEquals(25, result.getTotal());
        assertEquals(3, result.getPages());
        assertEquals(2, result.getPageNum());
        assertEquals(10, result.getPageSize());
        assertEquals(10, result.getList().size());
        assertEquals(11, result.getList().get(0).getId());
        assertEquals(1, result.getList().get(0).getOrderDetailList().size());
        assertNull(PageHelper.getLocalPage());
    }

    @Test
    void userFilterIsAppliedBeforePaginationWithoutLosingSearch() {
        current.setRole("USER");
        Orders filter = new Orders(); filter.setUserId(99); filter.setOrderNo("123");
        when(orders.selectAll(any())).thenAnswer(call -> {
            Orders actual = call.getArgument(0);
            assertEquals(7, actual.getUserId());
            assertEquals("123", actual.getOrderNo());
            assertNotNull(PageHelper.getLocalPage());
            Page<Orders> result = new Page<>(1, 10); result.setTotal(0);
            return result;
        });
        assertEquals(0, service.selectPage(filter, 1, 10).getTotal());
        assertNull(PageHelper.getLocalPage());
    }

    @Test
    void emptyAdminSearchReturnsZeroWithoutQueryingDetails() {
        when(orders.selectAll(any())).thenAnswer(call -> {
            Page<Orders> result = new Page<>(1, 10); result.setTotal(0); return result;
        });
        var result = service.selectPage(null, 1, 10);
        assertEquals(0, result.getTotal());
        assertTrue(result.getList().isEmpty());
        verifyNoInteractions(details);
        assertNull(PageHelper.getLocalPage());
    }

    @Test
    void mapperFailureDoesNotLeakPagingToLaterQueries() {
        when(orders.selectAll(any())).thenThrow(new IllegalStateException("query failed"));
        assertThrows(IllegalStateException.class, () -> service.selectPage(null, 2, 10));
        assertNull(PageHelper.getLocalPage());
    }

    @Test
    void invalidPageArgumentsAreRejectedWithoutQueries() {
        for (Integer page : new Integer[]{null, 0, -1}) {
            assertThrows(CustomException.class, () -> service.selectPage(null, page, 10));
        }
        for (Integer size : new Integer[]{null, 0, -1, 101}) {
            assertThrows(CustomException.class, () -> service.selectPage(null, 1, size));
        }
        verifyNoInteractions(orders, details);
        assertNull(PageHelper.getLocalPage());
    }
}

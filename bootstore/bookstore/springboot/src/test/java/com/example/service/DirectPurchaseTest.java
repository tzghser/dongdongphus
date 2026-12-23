package com.example.service;

import com.example.entity.*;
import com.example.exception.CustomException;
import com.example.mapper.*;
import com.example.utils.TokenUtils;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DirectPurchaseTest {
    private OrdersService service;
    private OrdersMapper orders;
    private OrderDetailMapper details;
    private GoodsMapper goods;
    private CartMapper carts;
    private UserMapper users;
    private AddressMapper addresses;
    private User me;
    private MockedStatic<TokenUtils> token;

    @BeforeEach
    void setup() {
        me = new User(); me.setId(1); me.setRole("USER");
        token = mockStatic(TokenUtils.class);
        token.when(TokenUtils::getCurrentUser).thenReturn(me);
        service = new OrdersService();
        orders = mock(OrdersMapper.class); details = mock(OrderDetailMapper.class);
        goods = mock(GoodsMapper.class); carts = mock(CartMapper.class);
        users = mock(UserMapper.class); addresses = mock(AddressMapper.class);
        ReflectionTestUtils.setField(service, "ordersMapper", orders);
        ReflectionTestUtils.setField(service, "orderDetailMapper", details);
        ReflectionTestUtils.setField(service, "goodsMapper", goods);
        ReflectionTestUtils.setField(service, "cartMapper", carts);
        ReflectionTestUtils.setField(service, "userMapper", users);
        ReflectionTestUtils.setField(service, "addressMapper", addresses);
        when(users.lockById(1)).thenReturn(me);
        Address address = new Address(); address.setId(3); address.setUserId(1);
        when(addresses.selectById(3)).thenReturn(address);
        Goods book = new Goods(); book.setId(4); book.setName("Test book");
        book.setStatus("上架"); book.setStore(10);
        book.setPrice(new BigDecimal("19.99")); book.setDiscount(new BigDecimal("0.85"));
        when(goods.lockById(4)).thenReturn(book);
        when(goods.reserve(4, 2)).thenReturn(1);
        when(orders.insert(any())).thenAnswer(call -> {
            ((Orders) call.getArgument(0)).setId(55); return 1;
        });
    }

    @AfterEach
    void close() { token.close(); }

    @Test
    void directPurchaseCreatesOrderWithoutTouchingCart() {
        service.buyNow(3, 4, 2);
        var order = ArgumentCaptor.forClass(Orders.class);
        verify(orders).insert(order.capture());
        assertEquals(1, order.getValue().getUserId());
        assertEquals(3, order.getValue().getAddressId());
        assertEquals("待支付", order.getValue().getStatus());
        assertEquals(new BigDecimal("33.98"), order.getValue().getTotal());
        var detail = ArgumentCaptor.forClass(OrderDetail.class);
        verify(details).insert(detail.capture());
        assertEquals(55, detail.getValue().getOrderId());
        assertEquals(4, detail.getValue().getGoodsId());
        assertEquals(2, detail.getValue().getNum());
        verify(goods).reserve(4, 2);
        verifyNoInteractions(carts);
        verify(users, never()).updateAccount(any(), any());
    }

    @Test
    void rejectsInvalidQuantityBeforeDatabaseChanges() {
        for (Integer quantity : new Integer[]{null, -1, 0, 10001}) {
            assertThrows(CustomException.class, () -> service.buyNow(3, 4, quantity));
        }
        verifyNoInteractions(orders, goods, carts, users);
    }

    @Test
    void rejectsAnotherUsersAddress() {
        Address other = new Address(); other.setUserId(2);
        when(addresses.selectById(3)).thenReturn(other);
        assertThrows(CustomException.class, () -> service.buyNow(3, 4, 2));
        verifyNoInteractions(orders, goods, carts);
    }

    @Test
    void rejectsMissingOrOffShelfGoods() {
        when(goods.lockById(4)).thenReturn(null);
        assertThrows(CustomException.class, () -> service.buyNow(3, 4, 2));
        Goods offShelf = new Goods(); offShelf.setStatus("下架");
        when(goods.lockById(4)).thenReturn(offShelf);
        assertThrows(CustomException.class, () -> service.buyNow(3, 4, 2));
        verifyNoInteractions(orders, carts);
        verify(goods, never()).reserve(any(), any());
    }

    @Test
    void insufficientStockDoesNotCreateOrder() {
        when(goods.reserve(4, 2)).thenReturn(0);
        assertThrows(CustomException.class, () -> service.buyNow(3, 4, 2));
        verifyNoInteractions(orders, details, carts);
    }

    @Test
    void adminCannotBuyAsOrdinaryUser() {
        me.setRole("ADMIN");
        assertThrows(CustomException.class, () -> service.buyNow(3, 4, 2));
        verifyNoInteractions(users, orders, goods, carts);
    }

    @Test
    void cartCheckoutStillRequiresSavedCartId() {
        Cart synthetic = new Cart(); synthetic.setGoodsId(4); synthetic.setNum(2);
        assertThrows(CustomException.class, () -> service.add(3, List.of(synthetic)));
        verifyNoInteractions(orders, goods, carts);
    }

    @Test
    void cartCheckoutUsesSavedQuantityAndRemovesOnlySelectedRow() {
        Cart request = new Cart(); request.setId(7); request.setGoodsId(999);
        request.setNum(999); request.setGoodsPrice(BigDecimal.ONE);
        Cart saved = new Cart(); saved.setId(7); saved.setGoodsId(4);
        saved.setUserId(1); saved.setNum(2);
        when(carts.selectById(7)).thenReturn(saved);
        service.add(3, List.of(request));
        var order = ArgumentCaptor.forClass(Orders.class);
        verify(orders).insert(order.capture());
        assertEquals(new BigDecimal("33.98"), order.getValue().getTotal());
        verify(carts).deleteById(7);
        verify(carts, times(1)).deleteById(any());
        verify(goods).reserve(4, 2);
    }
}

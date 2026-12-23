package com.example.service;

import cn.hutool.core.date.DateUtil;
import com.example.entity.Address;
import com.example.mapper.AddressMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import com.example.utils.Checks;

/**
 * 业务层方法
 */
@Service
public class AddressService {

    @Resource
    private AddressMapper addressMapper;

    public void add(Address address) {
        address.setId(null);address.setUserId(Checks.current().getId());Checks.text(address.getName(),50,"收货人");Checks.text(address.getAddress(),200,"地址");Checks.text(address.getPhone(),11,"手机号");Checks.contact(address.getPhone(),null);
        addressMapper.insert(address);
    }

    public void updateById(Address address) {
        Address old=selectById(address.getId());address.setUserId(old.getUserId());Checks.text(address.getName(),50,"收货人");Checks.text(address.getAddress(),200,"地址");Checks.text(address.getPhone(),11,"手机号");Checks.contact(address.getPhone(),null);
        addressMapper.updateById(address);
    }

    public void deleteById(Integer id) {
        selectById(id);
        addressMapper.deleteById(id);
    }

    public void deleteBatch(List<Integer> ids) {
        for (Integer id : ids) {
            deleteById(id);
        }
    }

    public Address selectById(Integer id) {
        Address item=addressMapper.selectById(id);Checks.require(item!=null,"记录不存在");Checks.owner(item.getUserId());return item;
    }

    public List<Address> selectAll(Address address) {
        if(address==null)address=new Address();if(!Checks.admin())address.setUserId(Checks.current().getId());
        return addressMapper.selectAll(address);
    }

    public PageInfo<Address> selectPage(Address address, Integer pageNum, Integer pageSize) {
        com.example.utils.Checks.require(pageNum!=null&&pageNum>0&&pageSize!=null&&pageSize>0&&pageSize<=100,"分页参数无效");
        if(address==null)address=new Address();if(!Checks.admin())address.setUserId(Checks.current().getId());
        PageHelper.startPage(pageNum, pageSize);
        List<Address> list = addressMapper.selectAll(address);
        return PageInfo.of(list);
    }

}

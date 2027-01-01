package com.fashionchain.service;

import com.fashionchain.dto.AddressForm;
import com.fashionchain.entity.UserAddress;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.UserAddressRepository;
import com.fashionchain.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class AddressService {

    private final UserAddressRepository addressRepository;
    private final UserRepository userRepository;

    public AddressService(UserAddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<UserAddress> listForUser(Long userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public UserAddress getForUser(Long userId, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy địa chỉ"));
    }

    @Transactional
    public UserAddress create(Long userId, AddressForm form) {
        boolean first = addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(userId).isEmpty();
        boolean makeDefault = first || form.isDefaultAddress();
        if (makeDefault) {
            addressRepository.clearDefault(userId);
        }
        UserAddress addr = new UserAddress();
        addr.setUser(userRepository.getReferenceById(userId));
        apply(addr, form);
        addr.setDefaultAddress(makeDefault);
        return addressRepository.save(addr);
    }

    @Transactional
    public UserAddress update(Long userId, Long addressId, AddressForm form) {
        UserAddress addr = getForUser(userId, addressId);
        if (form.isDefaultAddress()) {
            addressRepository.clearDefault(userId);
            addr.setDefaultAddress(true);
        }
        apply(addr, form);
        return addr;
    }

    @Transactional
    public void setDefault(Long userId, Long addressId) {
        UserAddress addr = getForUser(userId, addressId);
        addressRepository.clearDefault(userId);
        addr.setDefaultAddress(true);
    }

    @Transactional
    public void delete(Long userId, Long addressId) {
        UserAddress addr = getForUser(userId, addressId);
        boolean wasDefault = addr.isDefaultAddress();
        addressRepository.delete(addr);
        if (wasDefault) {
            addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(userId).stream()
                    .findFirst().ifPresent(a -> a.setDefaultAddress(true));
        }
    }

    private static void apply(UserAddress addr, AddressForm form) {
        addr.setRecipientName(form.getRecipientName().trim());
        addr.setPhone(form.getPhone().trim());
        addr.setAddressLine(form.getAddressLine().trim());
        addr.setWard(blankToNull(form.getWard()));
        addr.setDistrict(blankToNull(form.getDistrict()));
        addr.setCity(blankToNull(form.getCity()));
    }

    private static String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}

package com.fashionchain.service;

import com.fashionchain.dto.UploadedImage;
import com.fashionchain.entity.User;
import com.fashionchain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class UserServiceTest {

    UserRepository users = mock(UserRepository.class);
    ImageService images = mock(ImageService.class);
    UserService service = new UserService(users, images);

    @Test
    void updateAvatar_replacesUrlAndDeletesOld() {
        User u = new User();
        u.setAvatarPublicId("old");
        when(users.findById(7L)).thenReturn(Optional.of(u));
        MockMultipartFile f = new MockMultipartFile("avatar", "a.png", "image/png", new byte[5]);
        when(images.upload(f, "avatars")).thenReturn(new UploadedImage("https://cdn/a.png", "new"));

        service.updateAvatar(7L, f);

        assertThat(u.getAvatarUrl()).isEqualTo("https://cdn/a.png");
        assertThat(u.getAvatarPublicId()).isEqualTo("new");
        verify(images).delete("old");
    }
}

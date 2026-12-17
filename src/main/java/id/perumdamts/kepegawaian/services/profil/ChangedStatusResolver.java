package id.perumdamts.kepegawaian.services.profil;

import id.perumdamts.kepegawaian.dto.appwrite.AppwriteUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class ChangedStatusResolver {

    /**
     * Appwrite {@code $id} dari principal saat ini; null bila tidak ada sesi
     * (mis. seed sistem). Dipakai untuk stamping {@code disetujuiOleh}.
     */
    public String currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppwriteUser user)) {
            return null;
        }
        return user.get$id();
    }
}

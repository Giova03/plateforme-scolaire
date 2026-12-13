package fr.scolaria.securite;

import fr.scolaria.depot.UtilisateurRepository;
import fr.scolaria.entite.Utilisateur;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Chargement des comptes pour Spring Security (via JWT uniquement). */
@Service
public class ComptesDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurs;

    public ComptesDetailsService(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    public UserDetails loadUserByUsername(String id) throws UsernameNotFoundException {
        Utilisateur u = utilisateurs.findById(Long.parseLong(id))
                .orElseThrow(() -> new UsernameNotFoundException("Ressource introuvable."));
        return User.withUsername(String.valueOf(u.id))
                .password(u.motDePasse)
                .roles(u.role)
                .disabled(!u.actif)
                .build();
    }
}

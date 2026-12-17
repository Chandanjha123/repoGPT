package in.main.backend.repository;

import java.util.Optional;
import java.util.UUID; 

import org.springframework.data.jpa.repository.JpaRepository;

import in.main.backend.entity.User;

public interface UserRepository extends JpaRepository<User,UUID> {
    
    Optional<User> findByGithubId(long githubId);
}

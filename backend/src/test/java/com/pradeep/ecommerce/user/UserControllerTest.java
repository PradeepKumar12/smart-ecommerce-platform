package com.pradeep.ecommerce.user;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pradeep.ecommerce.exception.GlobalExceptionHandler;
import com.pradeep.ecommerce.exception.UserNotFoundException;
import com.pradeep.ecommerce.auth.JwtAuthenticationFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private UserRegistrationService userRegistrationService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void registerReturnsCreatedUserWithoutPassword() throws Exception {
        UserResponse response = new UserResponse(
                1L, "Pradeep", "Kumar", "pradeep@example.com",
                UserRole.CUSTOMER, null);
        when(userRegistrationService.register(any(RegisterUserRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Pradeep\",\"lastName\":\"Kumar\","
                                + "\"email\":\"pradeep@example.com\",\"password\":\"Password123!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L))
                .andExpect(jsonPath("$.data.email").value("pradeep@example.com"))
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    void registerRejectsInvalidEmailAndShortPassword() throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Pradeep\",\"lastName\":\"Kumar\","
                                + "\"email\":\"invalid\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void registerRejectsPasswordsMissingEachRequiredCharacterType() throws Exception {
        for (String password : new String[] {"password1!", "PASSWORD1!", "Password!!", "Password1"}) {
            mockMvc.perform(post("/api/users/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"firstName\":\"Test\",\"lastName\":\"User\","
                                    + "\"email\":\"test@example.com\",\"password\":\"" + password + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.password").exists());
        }
    }

    @Test
    void registrationAcceptsUnicodeLettersAndSymbols() throws Exception {
        UserResponse response = new UserResponse(
                1L, "Test", "User", "test@example.com", UserRole.CUSTOMER, null);
        when(userRegistrationService.register(any(RegisterUserRequest.class))).thenReturn(response);
        mockMvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Test\",\"lastName\":\"User\","
                                + "\"email\":\"test@example.com\",\"password\":\"\\u00c1\\u00e11!aaaa\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void getUserReturnsNotFound() throws Exception {
        when(userService.findById(99L, "pradeep@example.com"))
                .thenThrow(new UserNotFoundException(99L));

        mockMvc.perform(get("/api/users/99").principal(() -> "pradeep@example.com"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found with id: 99"));
    }

    @Test
    void getUserReturnsSuccessEnvelope() throws Exception {
        UserResponse response = new UserResponse(
                1L, "Pradeep", "Kumar", "pradeep@example.com", UserRole.CUSTOMER, null);
        when(userService.findById(1L, "pradeep@example.com")).thenReturn(response);

        mockMvc.perform(get("/api/users/1").principal(() -> "pradeep@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L));
    }
}

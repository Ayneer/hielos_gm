/** Body of POST /auth/password-reset: the PasswordResetRequest schema of OpenAPI. */
export interface PasswordResetRequestDto {
  token: string;
  password: string;
}

export class ContractCaseConfigurationError extends Error {
  readonly location: string | undefined;

  /**
   * The stack trace in the user's code that caused this error, if there is one.
   */
  readonly userFacingStackTrace: string | undefined;

  /**
   * @deprecated Use `userFacingStackTrace` (note the capitalisation) instead
   */
  readonly userFacingStacktrace: string | undefined;

  readonly contractCaseErrorCode: string;

  constructor(
    message: string,
    location: string | undefined,
    userFacingStackTrace: string | undefined,
    contractCaseErrorCode: string,
  ) {
    super(message);

    if (userFacingStackTrace !== '') {
      this.userFacingStackTrace = userFacingStackTrace;
      this.userFacingStacktrace = userFacingStackTrace;
    }

    if (location !== '') {
      this.location = location;
    }

    Object.setPrototypeOf(this, new.target.prototype);
    this.name = 'ContractCaseConfigurationError';
    if (this.userFacingStackTrace != null && this.userFacingStackTrace !== '') {
      this.stack = this.userFacingStackTrace.startsWith(
        'CaseConfigurationError',
      )
        ? `Contract${this.userFacingStackTrace}`
        : this.userFacingStackTrace;
    }

    this.contractCaseErrorCode = contractCaseErrorCode;
  }
}

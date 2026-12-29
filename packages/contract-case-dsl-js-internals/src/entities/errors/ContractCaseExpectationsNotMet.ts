export class ContractCaseExpectationsNotMet extends Error {
  /**
   * The stack trace in the user's code that caused this error, if there is one
   * (for example, when a `testResponse` function failed).
   */
  readonly userFacingStackTrace: string | undefined;

  /**
   * @deprecated Use `userFacingStackTrace` (note the capitalisation) instead
   */
  readonly userFacingStacktrace: string | undefined;

  constructor(message: string, userFacingStackTrace: string) {
    super(message);

    Object.setPrototypeOf(this, new.target.prototype);
    this.name = 'ContractCaseExpectationsNotMet';

    if (userFacingStackTrace != null && userFacingStackTrace !== '') {
      this.userFacingStackTrace = userFacingStackTrace;
      this.userFacingStacktrace = userFacingStackTrace;
      this.stack = userFacingStackTrace.startsWith('CaseConfigurationError')
        ? `Contract${userFacingStackTrace}`
        : userFacingStackTrace;
    }
  }
}

import { CONTEXT_VARIABLE_TYPE } from '@contract-case/case-entities-internal';
import { AnyMatcher } from '../base';

/**
 * Matches the content of a string variable that comes from a state. This is the
 * same as `StateVariable`, but it also tells ContractCase that the variable is
 * a string, for use inside matchers that need one. See {@link https://case.contract-testing.io/docs/defining-contracts/http-client/state-definitions | state
 * definitions}
 * and {@link https://case.contract-testing.io/docs/verifying-contracts/http-server/state-handlers | state handlers} for
 * more details.
 *
 * @public
 */
export class StringStateVariable extends AnyMatcher {
  /** @internal */
  readonly '_case:matcher:type': typeof CONTEXT_VARIABLE_TYPE;

  /** @internal */
  readonly '_case:matcher:variableName': string;

  /** @internal */
  readonly '_case:matcher:resolvesTo': 'string';

  /**
   * Matches the content of a string variable that comes from a state. This is the
   * same as `StateVariable`, but it also tells ContractCase that the variable is
   * a string, for use inside matchers that need one. See
   * {@link https://case.contract-testing.io/docs/defining-contracts/http-client/state-definitions | state definitions}
   * and {@link https://case.contract-testing.io/docs/verifying-contracts/http-server/state-handlers | state handlers} for
   * more details.
   * @param name - The name of the variable
   */
  constructor(name: string) {
    super(CONTEXT_VARIABLE_TYPE);
    this['_case:matcher:variableName'] = name;
    this['_case:matcher:resolvesTo'] = 'string';
  }

  /**
   * For non-TypeScript implementations (see `AnyMatcher.toJSON`)
   *
   * @privateRemarks
   * This comment and the implementation is boilerplate on all matchers to avoid
   * outputting duplicate unimportant documentation on all matcher classes of
   * the docs. Only modify this comment or the implementation via search and replace.
   */
  override toJSON(): unknown {
    return super.toJSON();
  }
}

import {
  BoundaryAnyMatcher,
  BoundaryContractDefiner,
  BoundaryMockDefinition,
  BoundaryPluginLoader,
} from '@contract-case/case-connector/cjs';
import { interactions } from '@contract-case/case-definition-dsl';

import {
  defaultPrinter,
  mapSuccess,
  mapConfig,
  mapSuccessConfig,
  mapFailingConfig,
  mapSuccessWithAny,
  mapInvokeableFunction,
  errorHandler,
  versionString,
} from '@contract-case/contract-case-dsl-js-internals';
import type {
  ContractCaseConfig,
  ContractCasePrinter,
  ContractWriteSuccess,
  IndividualFailedTestConfig,
  IndividualSuccessTestConfig,
} from '@contract-case/contract-case-dsl-js-internals';

const mapDefinition = (
  definition: ExampleDefinition,
): BoundaryMockDefinition => ({
  states: Array.isArray(definition.states) ? definition.states : [],
  definition: definition.definition,
});

export type ExampleDefinition = {
  // TODO types for states
  states?: Array<unknown>;
  definition: interactions.base.AnyInteractionDescriptor;
};

export class ContractCaseDefiner {
  private boundaryDefiner: BoundaryContractDefiner;

  private config: ContractCaseConfig;

  private printer: ContractCasePrinter;

  /**
   * @param config - The configuration for this contract definition
   * @param printer - Optional. Receives the logs and results from ContractCase.
   * Defaults to printing them on standard out
   */
  constructor(
    config: ContractCaseConfig,
    printer: ContractCasePrinter = defaultPrinter,
  ) {
    this.config = config;
    this.printer = printer;
    try {
      this.boundaryDefiner = new BoundaryContractDefiner(
        mapConfig({ ...config }),
        printer,
        printer,
        [versionString],
      );
    } catch (e) {
      // Hack since this object isn't constructed anyway
      this.boundaryDefiner = 'UNASSIGNED' as unknown as BoundaryContractDefiner;
      errorHandler(e as Error);
    }
  }

  async runInteraction<OtherR, OtherC extends Record<string, string>>(
    definition: ExampleDefinition,
    runConfig: IndividualSuccessTestConfig<OtherR, OtherC> = {},
  ): Promise<unknown> {
    // This is async so that anything thrown before there's a promise
    // becomes a rejection, instead of being thrown synchronously
    return this.boundaryDefiner
      .runInteraction(
        mapDefinition(definition),
        mapSuccessConfig({ ...this.config, ...runConfig }),
      )
      .then(mapSuccess)
      .catch(errorHandler);
  }

  async runRejectingInteraction<OtherR, OtherC extends Record<string, string>>(
    definition: ExampleDefinition,
    runConfig: IndividualFailedTestConfig<OtherR, OtherC> = {},
  ): Promise<unknown> {
    // This is async so that anything thrown before there's a promise
    // becomes a rejection, instead of being thrown synchronously
    return this.boundaryDefiner
      .runRejectingInteraction(
        mapDefinition(definition),
        mapFailingConfig({ ...this.config, ...runConfig }),
      )
      .then(mapSuccess)
      .catch(errorHandler);
  }

  /**
   * Loads one or more plugins, which must be the names of plugin packages
   * installed in the current project (eg with `npm install --save-dev`).
   *
   * Call this before running any interactions that need the plugin(s).
   *
   * @param pluginNames - The names of the plugin packages to load.
   * @returns a Promise that resolves once the plugins are loaded.
   */
  async loadPlugins(...pluginNames: string[]): Promise<void> {
    // This is async so that anything thrown before there's a promise
    // becomes a rejection, instead of being thrown synchronously
    return new BoundaryPluginLoader(
      mapConfig({ ...this.config, testRunId: 'DEFINER_LOAD_PLUGIN' }),
      this.printer,
      this.printer,
      [versionString],
    )
      .loadPlugins(pluginNames)
      .then(mapSuccess)
      .catch(errorHandler);
  }

  async endRecord(): Promise<ContractWriteSuccess> {
    // This is async so that anything thrown before there's a promise
    // becomes a rejection, instead of being thrown synchronously
    return this.boundaryDefiner
      .endRecord()
      .then((result) => mapSuccessWithAny<ContractWriteSuccess>(result))
      .catch(errorHandler);
  }

  registerFunction(
    handle: string,
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    invokeableFn: (...args: any[]) => any,
  ): void {
    try {
      return mapSuccess(
        this.boundaryDefiner.registerFunction(
          handle,
          mapInvokeableFunction(invokeableFn),
        ),
      );
    } catch (e) {
      return errorHandler(e as Error);
    }
  }

  stripMatchers<T>(matcherOrData: unknown): T {
    try {
      return mapSuccessWithAny(
        this.boundaryDefiner.stripMatchers(matcherOrData as BoundaryAnyMatcher),
      );
    } catch (e) {
      return errorHandler(e as Error);
    }
  }
}

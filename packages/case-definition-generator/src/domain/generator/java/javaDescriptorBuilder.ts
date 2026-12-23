import * as path from 'node:path';
import {
  isPassToMatcher,
  ParameterDeclaration,
} from '@contract-case/case-plugin-base';
import {
  JavaDescriptor,
  JavaFieldDescriptor,
  JavaConstructorDescriptor,
} from './types';
import { convertMarkdownToJavadoc } from './documentation';
import { InternalObjectDeclaration } from '../../typeSystem/internals';
import { UnreachableError } from '../../../entities/errors/unreachableError';

interface RecursiveRecord {
  [key: string]: string | RecursiveRecord;
}

const kindToPropertyName = (kind: InternalObjectDeclaration['kind']) => {
  switch (kind) {
    case 'interaction':
      return 'mock';
    case 'matcher':
      return 'matcher';
    case 'state':
      return 'state';
    default:
      throw new UnreachableError(
        `Unknown kind of object in kindToPropertyName`,
        kind,
      );
  }
};

/**
 * Creates field descriptors for all the fields that need to be generated.
 *
 * @param definition - The matcher definition containing parameters
 * @param kind - What kind of object we're creating
 * @returns Array of field descriptors
 */
const createFieldDescriptors = (
  definition: InternalObjectDeclaration,
): JavaFieldDescriptor[] => [
  {
    name: 'type',
    type: 'string',
    documentation: "ContractCase's internal type for this element",
    jsonPropertyName: `_case:${kindToPropertyName(definition.kind)}:type`,
    optional: false,
  },

  ...('constantParams' in definition && definition.constantParams != null
    ? Object.entries(definition.constantParams).map(
        ([name, value]): JavaFieldDescriptor => ({
          name,
          type: value === null ? 'null' : 'string',
          documentation: `Constant parameter ${name}`,
          jsonPropertyName: `_case:matcher:${name}`,
          optional: false,
          initialValue: value,
        }),
      )
    : []),
  ...('setup' in definition
    ? [
        {
          name: 'setup',
          type: 'InternalContractCaseCoreSetup',
          documentation:
            'Internal boilerplate that determines behaviour during definition (write) and verification (read)',
          jsonPropertyName: '_case:run:context:setup',
          optional: false,
          initialValue: definition.setup as unknown as RecursiveRecord,
        } as const,
      ]
    : []),
  ...definition.params.map((param) => ({
    name: param.name,
    type: param.type,
    documentation: convertMarkdownToJavadoc(param.documentation),
    jsonPropertyName:
      param.jsonPropertyName != null
        ? param.jsonPropertyName
        : `_case:${kindToPropertyName(definition.kind)}:${param.name}`,
    optional: !!param.optional,
  })),
];

/**
 * The type of a state object that has variables. The core engine only knows
 * one of these, and always reads the variables from the same property.
 */
const STATE_WITH_VARIABLES = {
  type: 'StateWithVariables',
  variablesProperty: 'variables',
};

const isStateVariables = (
  definition: InternalObjectDeclaration,
  param: ParameterDeclaration,
): boolean =>
  definition.kind === 'state' &&
  definition.type === STATE_WITH_VARIABLES.type &&
  param.jsonPropertyName === STATE_WITH_VARIABLES.variablesProperty;

/**
 * Creates constructor descriptors for all the constructors that need to be generated.
 *
 * @param definition - The matcher definition
 * @param namespace - Namespace prefix for the type value
 * @returns Array of constructor descriptors
 */
const createConstructorDescriptors = (
  definition: InternalObjectDeclaration,
  namespace: string,
): JavaConstructorDescriptor[] => {
  const constructors: JavaConstructorDescriptor[] = [];
  const requiredParams = definition.params
    .filter((p) => !p.optional)
    .filter((p) => !('initialValue' in p));
  const optionalParams = definition.params
    .filter((p) => p.optional)
    .filter((p) => !('initialValue' in p));
  const typeValue = `${namespace}:${definition.type}`;

  const allParams = [...requiredParams, ...optionalParams].map((param) =>
    isStateVariables(definition, param)
      ? { ...param, isStateVariables: true }
      : param,
  );
  const base = {
    parameters: allParams,
    documentation: convertMarkdownToJavadoc(definition.documentation),
    typeValue,
    optionalParamsToSetNull: [],
  };

  constructors.push({ ...base, requiredParamsOnly: false });

  // Without this, adding an optional parameter to a declaration would break
  // code that calls the constructor directly
  const exposedParams = allParams.flatMap((param) =>
    isPassToMatcher(param.type) ? param.type.exposedParams : [param],
  );
  if (
    exposedParams.some((param) => param.optional) &&
    exposedParams.some((param) => !param.optional)
  ) {
    constructors.push({ ...base, requiredParamsOnly: true });
  }

  return constructors;
};

const PACKAGE_PATH = ['io', 'contract_testing', 'contractcase', 'dsl'];

const toJavaPackageName = (namespace: string) =>
  namespace.toLowerCase().replace(/[^a-z]/, '_');

/**
 * Gets the package names (as an array of strings) for a given object
 * @param definition - The definition of the DSL object
 * @param category - The category that the object is in
 * @returns Array of package names
 */
const packageFor = (
  definition: InternalObjectDeclaration,
  category: string,
): string[] => {
  // Extracted because TS can't see it otherwise
  const { kind } = definition;
  switch (kind) {
    case 'matcher':
      return [...PACKAGE_PATH, 'matchers', toJavaPackageName(category)];
    case 'interaction':
      return [...PACKAGE_PATH, 'interactions', toJavaPackageName(category)];
    case 'state':
      return [...PACKAGE_PATH, 'states'];
    default:
      throw new UnreachableError(`Unknown kind of object in packageFor`, kind);
  }
};

/**
 * Gets the path for this object
 * @param definition - The definition of the DSL object
 * @param category - The category that the object is in
 * @returns The path for this object
 */
const pathFor = (
  definition: InternalObjectDeclaration,
  category: string,
): string =>
  path.join('src', 'main', 'java', ...packageFor(definition, category));

const baseJavaObject = (
  definition: InternalObjectDeclaration,
  category: string,
) => ({
  packageName: packageFor(definition, category).join('.'),
  basePath: pathFor(definition, category),
  className: definition.name,
  classDocumentation: convertMarkdownToJavadoc(definition.documentation),
  kind: definition.kind,
});

/**
 * Builds a complete JavaDescriptor from a MatcherDslDeclaration.
 * This function contains all the decision-making logic about what to generate,
 * separated from the actual generation logic.
 *
 * @param definition - Complete matcher declaration containing name, type, documentation, and parameters
 * @param category - the category for this matcher, used for grouping files together
 * @param namespace - Namespace prefix for the matcher type
 * @returns JavaDescriptor containing all information needed to generate the Java class
 */
export const buildJavaDescriptor = (
  definition: InternalObjectDeclaration,
  category: string,
  namespace: string,
): JavaDescriptor => ({
  ...baseJavaObject(definition, category),
  genericTypeParameter: 'M',
  fields: createFieldDescriptors(definition),
  constructors: createConstructorDescriptors(definition, namespace),
  currentRunModifiers:
    'currentRunModifiers' in definition &&
    definition.currentRunModifiers != null
      ? definition.currentRunModifiers
      : {},
  contextModifiers:
    'contextModifiers' in definition && definition.contextModifiers != null
      ? definition.contextModifiers
      : {},
});

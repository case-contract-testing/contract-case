import {
  ParameterType,
  ParameterDeclaration,
} from '@contract-case/case-plugin-base';

interface RecursiveRecord {
  [key: string]: string | RecursiveRecord;
}

/**
 * Describes a Java field that needs to be generated
 */
export type JavaFieldDescriptor = {
  /** The field name */
  name: string;
  /** The type of the field */
  type: ParameterType;
  /** Documentation for the field */
  documentation: string;
  /** The JSON property name for the \@JsonProperty annotation */
  jsonPropertyName: string;
  /** Whether this field is optional */
  optional: boolean;
  /**
   * If this is specified, then this is a constant field, and
   * shouldn't be used in the constructor. Additionally, it should be
   * initialised to the value specified here.
   */
  initialValue?: string | null | RecursiveRecord;
};

/**
 * Describes a constructor parameter in Java
 */
export type JavaParameterDescriptor = ParameterDeclaration & {
  /**
   * If true, this parameter is the map of variables for a state. Each variable
   * that isn't already a matcher must be matched by type, so that a state
   * handler can return a different value from the one in the contract.
   *
   * The wrapping is done by the hand-written `StateVariables` class, which is
   * in the same package as the generated states.
   */
  isStateVariables?: boolean;
};

/**
 * Describes a Java constructor that needs to be generated
 */
export type JavaConstructorDescriptor = {
  /** Parameters for this constructor */
  parameters: JavaParameterDescriptor[];
  /** Documentation for the constructor */
  documentation: string;
  /** The type value to assign (e.g., "_case:ArrayEachEntryLike") */
  typeValue: string;
  /** Optional parameters that should be set to null in this constructor */
  optionalParamsToSetNull: ParameterDeclaration[];
  /**
   * If true, this is a convenience constructor that only takes the required
   * parameters. It calls the constructor that takes every parameter, passing
   * null for the optional ones.
   */
  requiredParamsOnly: boolean;
};

/**
 * Describes the complete Java class that needs to be generated
 */
export type JavaDescriptor = {
  /** Package name for the Java class */
  packageName: string;
  /** The base path relative to the java source root */
  basePath: string;
  /** Name of the Java class */
  className: string;
  /**
   * What kind of object this is describing (used for selecting things like
   * interfaces to extend)
   */
  kind: 'matcher' | 'state' | 'interaction';
  /** Class-level documentation */
  classDocumentation: string;
  /** Generic type parameter for the class (e.g., "M") */
  genericTypeParameter: string;
  /** All fields that need to be generated */
  fields: JavaFieldDescriptor[];
  /** All constructors that need to be generated */
  constructors: JavaConstructorDescriptor[];
  /** Modifiers to add to the current run context */
  currentRunModifiers: Record<string, string>;
  /** Modifiers to add to the context object */
  contextModifiers: Record<string, string>;
};

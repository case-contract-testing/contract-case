import core from '../../entities/core';
import { LanguageGenerator } from '../types';
import { javaGenerator } from './java/javaGenerator';
import { tsGenerator } from './ts/tsGenerator';

describe.each([
  { generator: tsGenerator, name: 'typescript' },
  { generator: javaGenerator, name: 'java' },
])(
  'Language generator for $java',
  ({ generator }: { generator: LanguageGenerator }) => {
    it('generates a matcher as expected', async () => {
      expect(
        (
          await generator.generateDslCode(
            {
              kind: 'matcher',
              name: 'ArrayEachEntryMatches',
              type: 'ArrayEachEntryLike',
              documentation:
                'Matches an array where each element matches the provided matcher.',
              params: [
                {
                  name: 'matcher',
                  documentation:
                    'The matcher to match against each element of the array.',
                  type: 'AnyCaseMatcherOrData',
                },
                {
                  name: 'example',
                  documentation:
                    'Example data to use instead of the generated one',
                  type: { kind: 'array', type: 'AnyData' },
                  optional: true,
                },
              ],
            },
            'tests',
            '_case',
          )
        )[0]?.content,
      ).toMatchSnapshot();
    });

    it('works for the other case too', async () => {
      expect(
        (
          await generator.generateDslCode(
            {
              kind: 'matcher',
              name: 'ArrayContains',
              type: 'ArrayContains',
              documentation:
                'Matches an Array which contains elements that match the given matchers. Note that two different matchers may be satisfied by the same item in the array.',
              params: [
                {
                  name: 'matchers',
                  documentation:
                    'Any number of matchers, each of which must be found inside the array, in any order.',
                  type: { kind: 'array', type: 'AnyCaseMatcherOrData' },
                },
              ],
            },
            'tests',
            '_case',
          )
        )[0]?.content,
      ).toMatchSnapshot();
    });
    it('Generates a matcher with all the bells and whistles', async () => {
      expect(
        (
          await generator.generateDslCode(
            {
              kind: 'matcher',
              name: 'KitchenSink',
              type: 'KitchenSink',
              documentation: 'Illustrates all the possible features',
              params: [
                {
                  name: 'firstParam',
                  documentation:
                    'Any number of matchers, each of which must be found inside the array, in any order.',
                  type: { kind: 'array', type: 'AnyCaseMatcherOrData' },
                },
                {
                  name: 'passThroughExample',
                  documentation: 'Illustrates a passthrough matcher',
                  type: {
                    kind: 'PassToMatcher',
                    exposedParams: [
                      {
                        name: 'matchers',
                        documentation:
                          'This is really a parameter of the passthrough',
                        type: { kind: 'array', type: 'AnyCaseMatcherOrData' },
                      },
                    ],
                    matcherReference: {
                      name: 'ArrayContains',
                      category: 'arrays',
                      namespace: '_case',
                    },
                  },
                },
                {
                  name: 'someNullable',
                  documentation: 'illustrates required values that may be null',
                  acceptsNull: true,
                  type: 'AnyCaseMatcherOrData',
                },
                {
                  name: 'someOptional',
                  documentation: 'illustrates optional values',
                  optional: true,
                  type: 'string',
                },
              ],
              constantParams: {
                someConstant: 'someValue',
                someNull: null,
              },
              contextModifiers: {
                overallContextModifier: 'newContextValue',
              },
            },
            'tests',
            '_case',
          )
        )[0]?.content,
      ).toMatchSnapshot();
    });

    it('generates a state with variables as expected', async () => {
      const declaration = core.states?.find(
        ({ name }) => name === 'InStateWithVariables',
      );
      expect(
        (
          await generator.generateDslCode(
            { ...declaration!, kind: 'state' },
            'core',
            '_case',
          )
        )[0]?.content,
      ).toMatchSnapshot();
    });
  },
);

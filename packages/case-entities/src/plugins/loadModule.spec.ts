import * as fs from 'node:fs';
import * as os from 'node:os';
import * as path from 'node:path';

import { loadPluginModuleContents } from './loadModule';

// Jest can't do a dynamic import() without --experimental-vm-modules, so these
// all exercise the fallback to require().
describe('loadPluginModuleContents, when import() is not available', () => {
  const { getBuiltinModule } = process;
  let projectDir: string;

  beforeEach(() => {
    projectDir = fs.mkdtempSync(path.join(os.tmpdir(), 'case-plugins-'));
    // Plugins are loaded from the user's project, which is the working directory
    jest.spyOn(process, 'cwd').mockReturnValue(projectDir);
  });

  afterEach(() => {
    jest.restoreAllMocks();
    process.getBuiltinModule = getBuiltinModule;
    fs.rmSync(projectDir, { recursive: true, force: true });
  });

  const installPackage = (name: string, files: Record<string, string>) => {
    const packageDir = path.join(projectDir, 'node_modules', name);
    Object.entries(files).forEach(([fileName, contents]) => {
      const filePath = path.join(packageDir, fileName);
      fs.mkdirSync(path.dirname(filePath), { recursive: true });
      fs.writeFileSync(filePath, contents);
    });
  };

  const installEsmPlugin = () =>
    installPackage('esm-plugin', {
      'package.json': JSON.stringify({
        name: 'esm-plugin',
        type: 'module',
        exports: { '.': './lib/index.js', './subpath': './lib/other.mjs' },
      }),
      'lib/index.js':
        "import { name } from './name.js';\nexport default { name };",
      'lib/name.js': "export const name = 'from a relative import';",
      'lib/other.mjs': "export default { name: 'from a subpath' };",
    });

  it('loads an ES module, including its relative imports', async () => {
    installEsmPlugin();
    await expect(loadPluginModuleContents('esm-plugin')).resolves.toMatchObject(
      { default: { name: 'from a relative import' } },
    );
  });

  it("loads an ES module from a subpath in the package's exports", async () => {
    installEsmPlugin();
    await expect(
      loadPluginModuleContents('esm-plugin/subpath'),
    ).resolves.toMatchObject({ default: { name: 'from a subpath' } });
  });

  it("loads a CommonJS module in Jest's own module registry", async () => {
    installPackage('cjs-plugin', {
      'index.js': 'module.exports = { list: [] };',
    });
    const contents = (await loadPluginModuleContents('cjs-plugin')) as {
      list: unknown;
    };
    // Anything loaded outside Jest's registry has a different Array
    expect(contents.list).toBeInstanceOf(Array);
  });

  it('fails for a package that is not installed', async () => {
    await expect(
      loadPluginModuleContents('not-an-installed-plugin'),
    ).rejects.toMatchObject({
      name: 'CaseConfigurationError',
      contractCaseErrorCode: 'UNDOCUMENTED',
      message: expect.stringMatching(
        /^Unable to load plugin 'not-an-installed-plugin': Cannot find module/,
      ),
    });
  });

  it.each([
    ['a CommonJS module', 'index.js', "throw new Error('broken plugin');"],
    [
      'an ES module',
      'index.mjs',
      "export default {};\nthrow new Error('broken plugin');",
    ],
  ])(
    'reports the error that %s threw while loading',
    async (_kind, main, contents) => {
      installPackage('broken-plugin', {
        'package.json': JSON.stringify({ name: 'broken-plugin', main }),
        [main]: contents,
      });
      await expect(
        loadPluginModuleContents('broken-plugin'),
      ).rejects.toMatchObject({
        name: 'CaseConfigurationError',
        contractCaseErrorCode: 'UNDOCUMENTED',
        message: expect.stringMatching(
          /^Unable to load plugin 'broken-plugin': broken plugin\n/,
        ),
      });
    },
  );

  it('reports a syntax error in a CommonJS module', async () => {
    installPackage('invalid-plugin', { 'index.js': 'module.exports = {{;' });
    await expect(
      loadPluginModuleContents('invalid-plugin'),
    ).rejects.toMatchObject({
      name: 'CaseConfigurationError',
      message: expect.stringContaining("Unexpected token '{'"),
    });
  });

  it.each([
    ['before Node 22.3', undefined],
    [
      'before Node 22.12',
      () => ({
        createRequire: () => () => {
          throw Object.assign(new Error('require() of ES Module'), {
            code: 'ERR_REQUIRE_ESM',
          });
        },
      }),
    ],
  ])(
    'fails to load an ES module with a configuration error %s',
    async (_version, oldGetBuiltinModule) => {
      Object.assign(process, { getBuiltinModule: oldGetBuiltinModule });
      installEsmPlugin();
      await expect(
        loadPluginModuleContents('esm-plugin'),
      ).rejects.toMatchObject({
        name: 'CaseConfigurationError',
        contractCaseErrorCode: 'UNDOCUMENTED',
        message: expect.stringContaining(
          'Cannot use import statement outside a module',
        ),
      });
    },
  );
});

// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.uno;

import com.sun.star.lang.XSingleComponentFactory;
import com.sun.star.lang.XTypeProvider;
import com.sun.star.lib.uno.helper.Factory;
import com.sun.star.registry.XRegistryKey;

public final class RegistrationHandler {
    private RegistrationHandler() {}

    public static XSingleComponentFactory __getComponentFactory(String implName) {
        if (implName.equals(DwgImportFilter.IMPLEMENTATION_NAME)) {
            return Factory.createComponentFactory(
                    DwgImportFilter.class,
                    DwgImportFilter.SERVICE_NAMES);
        }
        return null;
    }

    public static boolean __writeRegistryServiceInfo(XRegistryKey xRegistryKey) {
        return Factory.writeRegistryServiceInfo(
                DwgImportFilter.IMPLEMENTATION_NAME,
                DwgImportFilter.SERVICE_NAMES,
                xRegistryKey);
    }
}


package com.suisuisui.moboxnative;

import org.junit.Test;
import static org.junit.Assert.*;

public class EngineStatusTest {
    @Test public void reportRequiresAllThreeEngineParts() {
        EngineStatus.Report report=new EngineStatus.Report(true,true,false,"missing Wine");
        assertFalse(report.ready());
        EngineStatus.Report complete=new EngineStatus.Report(true,true,true,"ready");
        assertTrue(complete.ready());
    }
}

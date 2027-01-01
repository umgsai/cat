using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using Com.Dianping.Cat;

namespace CatClientTest
{
    class PrintExceptionTest
    {
        public static void Test()
        {
            try
            {
                DoWork();
            }
            catch (Exception ex)
            {
                System.Console.Error.WriteLine("[WARN] PrintExceptionTest failed: {0}", ex);
                Cat.LogError(ex);
            }
        }

        private static void DoWork()
        {
            try
            {
                DoInternalWork();
            }
            catch (Exception ex)
            {
                System.Console.Error.WriteLine("[WARN] PrintExceptionTest failed: {0}", ex);
                throw new Exception("Exception in DoWork()", ex);
            }
        }

        private static void DoInternalWork()
        {
            throw new InvalidOperationException("my inner exception");
        }
    }
}

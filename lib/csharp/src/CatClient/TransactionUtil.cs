using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;

namespace Com.Dianping.Cat
{
    public class TransactionUtil
    {
        public static async Task<TResult> WrapWithForkedTransactionAsync<TResult>(string funcName, Func<Task<TResult>> func)
        {
            if (!Cat.Enabled)
                return await func.Invoke().ConfigureAwait(false);

            var forkedTran = Com.Dianping.Cat.Cat.NewForkedTransaction("remote", funcName);
            try
            {
                var result = await func.Invoke().ConfigureAwait(false);
                forkedTran.Status = Com.Dianping.Cat.CatConstants.SUCCESS;

                return result;
            }
            catch (Exception ex)
            {
                Util.Logger.WarnException(ex);
                forkedTran?.SetStatus(ex);
                throw;
            }
            finally
            {
                forkedTran?.Complete();
            }
        }

        public static async Task WrapWithForkedTransactionAsync(string funcName, Func<Task> func)
        {
            if (!Cat.Enabled)
            {
                await func.Invoke().ConfigureAwait(false);
                return;
            }

            var forkedTran = Com.Dianping.Cat.Cat.NewForkedTransaction("remote", funcName);
            try
            {
                await func.Invoke().ConfigureAwait(false);
                forkedTran.Status = Com.Dianping.Cat.CatConstants.SUCCESS;
            }
            catch (Exception ex)
            {
                Util.Logger.WarnException(ex);
                forkedTran?.SetStatus(ex);
                throw;
            }
            finally
            {
                forkedTran?.Complete();
            }
        }
    }
}

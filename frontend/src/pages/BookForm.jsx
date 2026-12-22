import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { Err } from '../components/Alert.jsx';

const empty = { name: '', categoryId: '', supplierId: '', unit: 'Quyển', importPrice: 0, salePrice: 0, minStock: 10, initialStock: 0 };

export default function BookForm() {
  const { id } = useParams();
  const nav = useNavigate();
  const [f, setF] = useState(empty);
  const [code, setCode] = useState('');
  const [stock, setStock] = useState(0);
  const [cats, setCats] = useState([]);
  const [sups, setSups] = useState([]);
  const [err, setErr] = useState('');

  useEffect(() => {
    api('/categories').then(setCats); api('/suppliers').then(setSups);
    if (id) {
      api('/books/' + id).then((b) => {
        setCode(b.code); setStock(b.stock);
        setF({ name: b.name, categoryId: b.categoryId, supplierId: b.supplierId, unit: b.unit,
               importPrice: b.importPrice, salePrice: b.salePrice, minStock: b.minStock, initialStock: 0 });
      }).catch((e) => setErr(e.message));
    }
  }, [id]);

  const bind = (k) => ({ value: f[k], onChange: (e) => setF({ ...f, [k]: e.target.value }) });
  const submit = async (e) => {
    e.preventDefault(); setErr('');
    const body = {
      name: f.name, categoryId: Number(f.categoryId) || null, supplierId: Number(f.supplierId) || null, unit: f.unit,
      importPrice: Number(f.importPrice) || 0, salePrice: Number(f.salePrice) || 0,
      minStock: Number(f.minStock) || 0, initialStock: Number(f.initialStock) || 0
    };
    try {
      await api(id ? '/books/' + id : '/books', { method: id ? 'PUT' : 'POST', body });
      nav('/books');
    } catch (x) { setErr(x.message); }
  };

  return (
    <>
      <h1>{id ? `Sửa sách ${code}` : 'Thêm sách mới'}</h1>
      <Err text={err} />
      <form className="card" style={{ maxWidth: 760 }} onSubmit={submit}>
        <div className="grid2">
          <div className="full"><label>Tên sách *</label><input {...bind('name')} required /></div>
          <div><label>Thể loại *</label>
            <select {...bind('categoryId')} required><option value="">-- Chọn --</option>
              {cats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></div>
          <div><label>Nhà cung cấp * {!id && <span className="muted">(mã sách tự sinh theo nhà cung cấp)</span>}</label>
            <select {...bind('supplierId')} required><option value="">-- Chọn --</option>
              {sups.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}</select></div>
          <div><label>Đơn vị tính</label><input {...bind('unit')} /></div>
          <div><label>Tồn tối thiểu (cảnh báo sắp hết)</label><input type="number" min="0" {...bind('minStock')} /></div>
          <div><label>Đơn giá nhập (đ)</label><input type="number" min="0" {...bind('importPrice')} /></div>
          <div><label>Đơn giá bán (đ)</label><input type="number" min="0" {...bind('salePrice')} /></div>
          {!id && <div><label>Số lượng tồn ban đầu</label><input type="number" min="0" {...bind('initialStock')} /></div>}
          {id && <div><label>Tồn kho hiện tại (thay đổi bằng phiếu nhập kho)</label><input value={stock} disabled /></div>}
        </div>
        <div style={{ marginTop: 14 }}>
          <button className="btn p" type="submit">Lưu</button>{' '}
          <Link className="btn" to="/books">Hủy</Link>
        </div>
      </form>
    </>
  );
}
